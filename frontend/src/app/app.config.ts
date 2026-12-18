import { ApplicationConfig, importProvidersFrom, provideZoneChangeDetection } from '@angular/core';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideRouter, withComponentInputBinding, withInMemoryScrolling } from '@angular/router';
import { provideAnimationsAsync } from '@angular/platform-browser/animations/async';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';
import { TablerIconsModule } from 'angular-tabler-icons';
import {
  IconAlertTriangle,
  IconBuildingStore,
  IconCash,
  IconBuildingWarehouse,
  IconCategory,
  IconCreditCard,
  IconEdit,
  IconFileSpreadsheet,
  IconHistory,
  IconHome,
  IconKey,
  IconLock,
  IconLogout,
  IconMenu2,
  IconMinus,
  IconPackage,
  IconPlus,
  IconPrinter,
  IconReceipt,
  IconSearch,
  IconShoppingCart,
  IconTrash,
  IconTruck,
  IconUser,
  IconUsers,
  IconUpload,
  IconX,
  IconArrowUpRight,
  IconArrowDownRight,
  IconCurrencyDollar,
  IconChartBar,
  IconPackageOff,
  IconHourglass,
  IconRefresh,
  IconLayoutDashboard,
  IconTruckDelivery,
  IconArrowLeft,
} from 'angular-tabler-icons/icons';
import { NgScrollbarModule } from 'ngx-scrollbar';

import { routes } from './app.routes';
import { MaterialModule } from './material.module';
import { authInterceptor } from './core/auth/auth.interceptor';

export const appConfig: ApplicationConfig = {
  providers: [
    provideZoneChangeDetection({ eventCoalescing: true }),
    provideRouter(
      routes,
      withInMemoryScrolling({ scrollPositionRestoration: 'enabled', anchorScrolling: 'enabled' }),
      withComponentInputBinding()
    ),
    provideHttpClient(withInterceptors([authInterceptor])),
    provideAnimationsAsync(),
    importProvidersFrom(
      FormsModule,
      ReactiveFormsModule,
      MaterialModule,
      // Solo los iconos que se usan; al agregar uno nuevo, importarlo aqui.
      TablerIconsModule.pick({
        IconAlertTriangle,
        IconBuildingStore,
        IconCash,
        IconBuildingWarehouse,
        IconCategory,
        IconCreditCard,
        IconEdit,
        IconFileSpreadsheet,
        IconHistory,
        IconHome,
        IconKey,
        IconLock,
        IconLogout,
        IconMenu2,
        IconMinus,
        IconPackage,
        IconPlus,
        IconPrinter,
        IconReceipt,
        IconSearch,
        IconShoppingCart,
        IconTrash,
        IconTruck,
        IconUpload,
        IconUser,
        IconUsers,
        IconX,
        IconArrowUpRight,
        IconArrowDownRight,
        IconCurrencyDollar,
        IconChartBar,
        IconPackageOff,
        IconHourglass,
        IconRefresh,
        IconLayoutDashboard,
        IconTruckDelivery,
        IconArrowLeft,
      }),
      NgScrollbarModule
    ),
  ],
};
