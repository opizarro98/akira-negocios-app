package ec.akira.akira_negocios.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ec.akira.akira_negocios.error.BusinessException;
import ec.akira.akira_negocios.error.DuplicateResourceException;
import ec.akira.akira_negocios.error.ResourceNotFoundException;
import ec.akira.akira_negocios.model.dto.supplier.SupplierRequest;
import ec.akira.akira_negocios.model.dto.supplier.SupplierResponse;
import ec.akira.akira_negocios.model.entity.Person;
import ec.akira.akira_negocios.model.entity.Supplier;
import ec.akira.akira_negocios.model.enumEntity.TypePersonEnum;
import ec.akira.akira_negocios.repository.PersonRepo;
import ec.akira.akira_negocios.repository.SupplierRepo;
import ec.akira.akira_negocios.service.PersonService;
import ec.akira.akira_negocios.service.SupplierService;
import ec.akira.akira_negocios.service.mapper.PersonMapper;
import ec.akira.akira_negocios.util.PendingSupplierData;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SupplierServiceImpl implements SupplierService {

    private final SupplierRepo supplierRepo;
    private final PersonRepo personRepo;
    private final PersonService personService;
    private final PersonMapper personMapper;

    @Override
    @Transactional(readOnly = true)
    public List<SupplierResponse> findAll(boolean includeInactive) {
        List<Supplier> suppliers = includeInactive ? supplierRepo.findAllByOrderByCompanyNameAsc()
                : supplierRepo.findByActiveTrueOrderByCompanyNameAsc();
        return suppliers.stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public SupplierResponse findById(Long id) {
        return toResponse(get(id));
    }

    @Override
    @Transactional
    public SupplierResponse create(SupplierRequest request) {
        rejectTemporaryIdentification(request.person().identification());
        Person person = personService.resolve(request.person(), TypePersonEnum.PROVEEDOR);
        if (supplierRepo.existsByPersonPersonId(person.getPersonId())) {
            throw new DuplicateResourceException("Ya existe un proveedor con esa identificacion");
        }
        Supplier supplier = new Supplier();
        supplier.setPerson(person);
        apply(request, supplier);
        return toResponse(supplierRepo.save(supplier));
    }

    @Override
    @Transactional
    public SupplierResponse update(Long id, SupplierRequest request) {
        Supplier supplier = get(id);
        Person person = supplier.getPerson();
        String current = person.getIdentification();
        String requested = request.person().identification().trim();
        if (!current.equals(requested)) {
            // Solo la identificacion temporal de un proveedor pendiente se reemplaza por la real.
            if (!PendingSupplierData.isTemporaryIdentification(current)) {
                throw new BusinessException("La identificacion de un proveedor no se puede cambiar");
            }
            rejectTemporaryIdentification(requested);
            if (personRepo.existsByIdentification(requested)) {
                throw new DuplicateResourceException("Ya existe una persona registrada con la identificacion "
                        + requested);
            }
            person.setIdentification(requested);
        }
        personMapper.update(request.person(), person);
        apply(request, supplier);
        return toResponse(supplierRepo.save(supplier));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Supplier supplier = get(id);
        supplier.setActive(false);
        supplierRepo.save(supplier);
    }

    @Override
    @Transactional
    public Long createPending(String companyName) {
        Person person = personRepo.save(Person.builder()
                .identification(PendingSupplierData.newIdentification())
                .firstName(PendingSupplierData.FIRST_NAME)
                .lastName(PendingSupplierData.LAST_NAME)
                .type(TypePersonEnum.PROVEEDOR)
                .build());
        Supplier supplier = new Supplier();
        supplier.setPerson(person);
        supplier.setCompanyName(companyName.trim());
        return supplierRepo.save(supplier).getSupplierId();
    }

    private static void rejectTemporaryIdentification(String identification) {
        if (PendingSupplierData.isTemporaryIdentification(identification)) {
            throw new BusinessException("Ingrese el RUC o la cedula real del proveedor");
        }
    }

    private void apply(SupplierRequest request, Supplier supplier) {
        supplier.setCompanyName(request.companyName().trim());
        supplier.setPaymentTerms(request.paymentTerms());
        supplier.setCreditDays(request.creditDays());
    }

    private Supplier get(Long id) {
        return supplierRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Proveedor", id));
    }

    private SupplierResponse toResponse(Supplier s) {
        return new SupplierResponse(s.getSupplierId(), s.getCompanyName(), s.getPaymentTerms(), s.getCreditDays(),
                s.getActive(), personMapper.toResponse(s.getPerson()),
                PendingSupplierData.missingData(s.getPerson()));
    }
}
