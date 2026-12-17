package ec.akira.akira_negocios.repository;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.DayMovements;
import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.DaySales;
import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.ExpiringProduct;
import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.LabelAmount;
import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.OpenCash;
import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.Receivable;
import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.RecentMovement;
import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.RecentSale;
import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.SalesTotals;
import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.StockAlert;
import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.TopProduct;
import ec.akira.akira_negocios.model.enumEntity.StatusSaleEnum;
import ec.akira.akira_negocios.model.enumEntity.TypeInventoryMovementEnum;
import lombok.RequiredArgsConstructor;

/**
 * Consultas de solo lectura para los tableros de inicio. Son agregaciones (sumas por dia, por forma
 * de pago...) que en SQL quedan mas claras que en JPQL.
 *
 * Filtros: branchId null = todas las sucursales; userId null = todos los vendedores. Las ventas
 * ANULADA nunca se cuentan.
 */
@Repository
@RequiredArgsConstructor
public class DashboardQueries {

    /** Condicion comun sobre la tabla sale (alias s). */
    private static final String SALE_FILTER = " " + """
            s.status <> 'ANULADA'
            and (cast(:branchId as bigint) is null or s.branch_id = :branchId)
            and (cast(:userId as bigint) is null or s.user_id = :userId)
            """;

    private final NamedParameterJdbcTemplate jdbc;

    private static MapSqlParameterSource params(Long branchId, Long userId) {
        return new MapSqlParameterSource().addValue("branchId", branchId).addValue("userId", userId);
    }

    private static MapSqlParameterSource range(Long branchId, Long userId, LocalDateTime from, LocalDateTime to) {
        return params(branchId, userId).addValue("from", Timestamp.valueOf(from)).addValue("to", Timestamp.valueOf(to));
    }

    // ---------------------------------------------------------------- ventas

    public SalesTotals salesTotals(Long branchId, Long userId, LocalDateTime from, LocalDateTime to) {
        return jdbc.queryForObject("select coalesce(sum(s.total), 0) total, count(*) n from sale s where "
                + SALE_FILTER + " and s.date >= :from and s.date < :to",
                range(branchId, userId, from, to),
                (rs, i) -> new SalesTotals(rs.getBigDecimal("total"), rs.getLong("n")));
    }

    /** Solo los dias con ventas; el servicio rellena los dias vacios. */
    public List<DaySales> salesByDay(Long branchId, Long userId, LocalDateTime from, LocalDateTime to) {
        return jdbc.query("""
                select cast(s.date as date) d, sum(s.total) total,
                       sum(coalesce(cd.original_amount, 0)) credit, count(*) n
                from sale s
                left join client_debt cd on cd.sale_id = s.sale_id
                where """ + SALE_FILTER + """
                  and s.date >= :from and s.date < :to
                group by cast(s.date as date)
                """, range(branchId, userId, from, to),
                (rs, i) -> new DaySales(rs.getDate("d").toLocalDate(), rs.getBigDecimal("total"),
                        rs.getBigDecimal("credit"), rs.getLong("n")));
    }

    /** Cobrado por forma de pago, mas la parte a credito con la etiqueta CREDITO. */
    public List<LabelAmount> paymentMethods(Long branchId, Long userId, LocalDateTime from, LocalDateTime to) {
        return jdbc.query("""
                select label, sum(amount) amount, count(*) n from (
                    select sp.payment_method label, sp.amount amount
                    from sale_payment sp join sale s on s.sale_id = sp.sale_id
                    where """ + SALE_FILTER + """
                      and s.date >= :from and s.date < :to
                    union all
                    select 'CREDITO', cd.original_amount
                    from client_debt cd join sale s on s.sale_id = cd.sale_id
                    where """ + SALE_FILTER + """
                      and s.date >= :from and s.date < :to
                ) x
                group by label
                order by amount desc
                """, range(branchId, userId, from, to), DashboardQueries::labelAmount);
    }

    public List<LabelAmount> salesBySeller(Long branchId, LocalDateTime from, LocalDateTime to, int limit) {
        return jdbc.query("""
                select concat(p.first_name, ' ', p.last_name) label, sum(s.total) amount, count(*) n
                from sale s
                join users u on u.user_id = s.user_id
                join person p on p.person_id = u.person_id
                where """ + SALE_FILTER + """
                  and s.date >= :from and s.date < :to
                group by p.first_name, p.last_name
                order by amount desc
                limit :limit
                """, range(branchId, null, from, to).addValue("limit", limit), DashboardQueries::labelAmount);
    }

    public List<TopProduct> topProducts(Long branchId, Long userId, LocalDateTime from, LocalDateTime to, int limit) {
        return jdbc.query("""
                select p.product_id, p.name, c.name category, sum(d.quantity) qty,
                       sum(d.subtotal + d.tax_amount) total
                from sale_detail d
                join sale s on s.sale_id = d.sale_id
                join product p on p.product_id = d.product_id
                join category c on c.category_id = p.category_id
                where """ + SALE_FILTER + """
                  and s.date >= :from and s.date < :to
                group by p.product_id, p.name, c.name
                order by total desc
                limit :limit
                """, range(branchId, userId, from, to).addValue("limit", limit),
                (rs, i) -> new TopProduct(rs.getLong("product_id"), rs.getString("name"), rs.getString("category"),
                        rs.getLong("qty"), rs.getBigDecimal("total")));
    }

    /** Ultimas ventas, incluidas las anuladas para que se vea que paso. */
    public List<RecentSale> recentSales(Long branchId, Long userId, int limit) {
        return jdbc.query("""
                select s.sale_id, s.date, s.total, s.status,
                       case when cp.person_id is null then null
                            else concat(cp.first_name, ' ', cp.last_name) end client_name,
                       concat(up.first_name, ' ', up.last_name) seller
                from sale s
                join users u on u.user_id = s.user_id
                join person up on up.person_id = u.person_id
                left join client c on c.client_id = s.client_id
                left join person cp on cp.person_id = c.person_id
                where (cast(:branchId as bigint) is null or s.branch_id = :branchId)
                  and (cast(:userId as bigint) is null or s.user_id = :userId)
                order by s.date desc, s.sale_id desc
                limit :limit
                """, params(branchId, userId).addValue("limit", limit),
                (rs, i) -> new RecentSale(rs.getLong("sale_id"), toDateTime(rs, "date"), rs.getString("client_name"),
                        rs.getString("seller"), rs.getBigDecimal("total"),
                        StatusSaleEnum.valueOf(rs.getString("status"))));
    }

    /** Deudas pendientes de las ventas filtradas; con ambos filtros en null incluye las que no tienen venta. */
    public Receivable receivable(Long branchId, Long userId, LocalDate today) {
        return jdbc.queryForObject("""
                select count(*) n, coalesce(sum(cd.pending_amount), 0) amount,
                       count(*) filter (where cd.due_date < :today) overdue_n,
                       coalesce(sum(cd.pending_amount) filter (where cd.due_date < :today), 0) overdue_amount
                from client_debt cd
                left join sale s on s.sale_id = cd.sale_id
                where cd.status = 'PENDIENTE'
                  and (cast(:branchId as bigint) is null or s.branch_id = :branchId)
                  and (cast(:userId as bigint) is null or s.user_id = :userId)
                """, params(branchId, userId).addValue("today", Date.valueOf(today)),
                (rs, i) -> new Receivable(rs.getLong("n"), rs.getBigDecimal("amount"), rs.getLong("overdue_n"),
                        rs.getBigDecimal("overdue_amount")));
    }

    public List<OpenCash> openCashSessions(Long branchId) {
        return jdbc.query("""
                select cs.cash_session_id, u.username, concat(p.first_name, ' ', p.last_name) full_name,
                       b.name branch_name, cs.opened_at
                from cash_session cs
                join users u on u.user_id = cs.user_id
                join person p on p.person_id = u.person_id
                join branch b on b.branch_id = cs.branch_id
                where cs.status = 'ABIERTA'
                  and (cast(:branchId as bigint) is null or cs.branch_id = :branchId)
                order by cs.opened_at
                """, params(branchId, null),
                (rs, i) -> new OpenCash(rs.getLong("cash_session_id"), rs.getString("username"),
                        rs.getString("full_name"), rs.getString("branch_name"), toDateTime(rs, "opened_at")));
    }

    // -------------------------------------------------------------- clientes

    public long activeClients() {
        return count("select count(*) from client where active", new MapSqlParameterSource());
    }

    public long clientsCreatedSince(LocalDateTime from) {
        return count("select count(*) from client where active and created_at >= :from",
                new MapSqlParameterSource("from", Timestamp.valueOf(from)));
    }

    // ------------------------------------------------------------ inventario

    /**
     * Stock por producto activo y sucursal activa; un producto sin fila en branch_product tiene stock 0,
     * igual que en la pantalla de inventario.
     */
    private static final String STOCK_ROWS = """
            from product p
            join category c on c.category_id = p.category_id
            cross join branch b
            left join branch_product bp on bp.product_id = p.product_id and bp.branch_id = b.branch_id
            where p.active and b.active
              and (cast(:branchId as bigint) is null or b.branch_id = :branchId)
            """;

    /** Pares producto/sucursal con stock en o bajo el minimo. */
    public long lowStockCount(Long branchId) {
        return count("select count(*) " + STOCK_ROWS + " and coalesce(bp.stock, 0) <= p.minimum_stock",
                params(branchId, null));
    }

    public long outOfStockCount(Long branchId) {
        return count("select count(*) " + STOCK_ROWS + " and coalesce(bp.stock, 0) <= 0", params(branchId, null));
    }

    public long activeProducts() {
        return count("select count(*) from product where active", new MapSqlParameterSource());
    }

    public long totalUnits(Long branchId) {
        return count("select coalesce(sum(greatest(coalesce(bp.stock, 0), 0)), 0) " + STOCK_ROWS,
                params(branchId, null));
    }

    /** Productos con stock bajo, los mas faltantes primero (mayor diferencia contra el minimo). */
    public List<StockAlert> lowStockItems(Long branchId, int limit) {
        return jdbc.query("select p.product_id, p.name, c.name category, coalesce(bp.stock, 0) stock, "
                + "p.minimum_stock " + STOCK_ROWS + """
                  and coalesce(bp.stock, 0) <= p.minimum_stock
                order by coalesce(bp.stock, 0) - p.minimum_stock, p.name
                limit :limit
                """, params(branchId, null).addValue("limit", limit),
                (rs, i) -> new StockAlert(rs.getLong("product_id"), rs.getString("name"), rs.getString("category"),
                        rs.getInt("stock"), rs.getInt("minimum_stock")));
    }

    /** Unidades por categoria (amount) y productos activos de esa categoria (count). */
    public List<LabelAmount> stockByCategory(Long branchId) {
        return jdbc.query("select c.name label, sum(greatest(coalesce(bp.stock, 0), 0)) amount, "
                + "count(distinct p.product_id) n " + STOCK_ROWS + """
                group by c.name
                order by amount desc, c.name
                """, params(branchId, null), DashboardQueries::labelAmount);
    }

    /** Productos con stock que vencen hasta "until" (incluye los ya vencidos). */
    public long expiringCount(Long branchId, LocalDate until) {
        return count("select count(*) " + STOCK_ROWS
                + " and p.expiration_date is not null and p.expiration_date <= :until and coalesce(bp.stock, 0) > 0",
                params(branchId, null).addValue("until", Date.valueOf(until)));
    }

    public List<ExpiringProduct> expiring(Long branchId, LocalDate until, int limit) {
        return jdbc.query("select p.product_id, p.name, p.expiration_date, coalesce(bp.stock, 0) stock "
                + STOCK_ROWS + """
                  and p.expiration_date is not null and p.expiration_date <= :until and coalesce(bp.stock, 0) > 0
                order by p.expiration_date, p.name
                limit :limit
                """, params(branchId, null).addValue("until", Date.valueOf(until)).addValue("limit", limit),
                (rs, i) -> new ExpiringProduct(rs.getLong("product_id"), rs.getString("name"),
                        rs.getDate("expiration_date").toLocalDate(), rs.getInt("stock")));
    }

    /** Solo los dias con movimientos; el servicio rellena los dias vacios. */
    public List<DayMovements> movementsByDay(Long branchId, LocalDateTime from, LocalDateTime to) {
        return jdbc.query("""
                select cast(m.date as date) d,
                       coalesce(sum(m.quantity) filter (where m.type = 'ENTRADA'), 0) entries,
                       coalesce(sum(m.quantity) filter (where m.type = 'SALIDA'), 0) exits
                from inventory_movement m
                where m.branch_id = :branchId and m.date >= :from and m.date < :to
                group by cast(m.date as date)
                """, range(branchId, null, from, to),
                (rs, i) -> new DayMovements(rs.getDate("d").toLocalDate(), rs.getLong("entries"), rs.getLong("exits")));
    }

    public long movementsCount(Long branchId, LocalDateTime from, LocalDateTime to) {
        return count("select count(*) from inventory_movement m "
                + "where m.branch_id = :branchId and m.date >= :from and m.date < :to", range(branchId, null, from, to));
    }

    public List<RecentMovement> recentMovements(Long branchId, int limit) {
        return jdbc.query("""
                select m.inventory_movement_id, m.date, m.type, p.name product, m.quantity, m.reason, u.username
                from inventory_movement m
                join product p on p.product_id = m.product_id
                join users u on u.user_id = m.user_id
                where m.branch_id = :branchId
                order by m.date desc, m.inventory_movement_id desc
                limit :limit
                """, params(branchId, null).addValue("limit", limit),
                (rs, i) -> new RecentMovement(rs.getLong("inventory_movement_id"), toDateTime(rs, "date"),
                        TypeInventoryMovementEnum.valueOf(rs.getString("type")), rs.getString("product"),
                        rs.getInt("quantity"), rs.getString("reason"), rs.getString("username")));
    }

    /** Proveedores creados al importar productos que aun tienen la identificacion temporal. */
    public long incompleteSuppliers() {
        return count("""
                select count(*) from supplier s join person p on p.person_id = s.person_id
                where s.active and p.identification like 'PEND-%'
                """, new MapSqlParameterSource());
    }

    // --------------------------------------------------------------- helpers

    private long count(String sql, MapSqlParameterSource params) {
        Long value = jdbc.queryForObject(sql, params, Long.class);
        return value == null ? 0 : value;
    }

    private static LabelAmount labelAmount(ResultSet rs, int i) throws SQLException {
        return new LabelAmount(rs.getString("label"), rs.getBigDecimal("amount"), rs.getLong("n"));
    }

    private static LocalDateTime toDateTime(ResultSet rs, String column) throws SQLException {
        Timestamp ts = rs.getTimestamp(column);
        return ts == null ? null : ts.toLocalDateTime();
    }
}
