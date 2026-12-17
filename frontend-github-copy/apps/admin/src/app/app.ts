import {
  ChangeDetectionStrategy,
  Component,
  computed,
  signal,
} from '@angular/core';
import { RouterModule } from '@angular/router';

import {
  ButtonComponent,
  CardComponent,
} from '@frontend/ui';

@Component({
  imports: [
    RouterModule,
    ButtonComponent,
    CardComponent,
  ],
  selector: 'admin-root',
  templateUrl: './app.html',
  styleUrl: './app.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class App {
  readonly navItems = [
    { id: 'overview', label: 'نظرة عامة', icon: '▦' },
    { id: 'products', label: 'المنتجات', icon: '□' },
    { id: 'orders', label: 'الطلبات', icon: '▤' },
    { id: 'customers', label: 'العملاء', icon: '♙' },
    { id: 'inventory', label: 'المخزون', icon: '▧' },
    { id: 'settings', label: 'الإعدادات', icon: '⚙' },
  ] as const;

  readonly activeNav = signal('overview');

  readonly activeNavLabel = computed(() =>
    this.navItems.find((item) => item.id === this.activeNav())?.label
      ?? 'نظرة عامة',
  );

  readonly refreshMessage = signal('بيانات تجريبية للعرض');

  readonly statistics = [
    {
      id: 'sales',
      label: 'إجمالي المبيعات',
      value: '48,250 ج.م.',
      change: '+12.5%',
      icon: '↗',
      tone: 'blue',
      description: 'مقارنة بالفترة السابقة',
    },
    {
      id: 'orders',
      label: 'الطلبات',
      value: '1,284',
      change: '+8.2%',
      icon: '▤',
      tone: 'purple',
      description: 'مقارنة بالفترة السابقة',
    },
    {
      id: 'customers',
      label: 'العملاء',
      value: '856',
      change: '+5.4%',
      icon: '♙',
      tone: 'green',
      description: 'مقارنة بالفترة السابقة',
    },
    {
      id: 'products',
      label: 'المنتجات',
      value: '342',
      change: '12 منخفض',
      icon: '□',
      tone: 'orange',
      description: 'منتجات تحتاج إلى متابعة المخزون',
    },
  ] as const;

  readonly revenuePoints = [
    { day: 'السبت', value: 38 },
    { day: 'الأحد', value: 56 },
    { day: 'الإثنين', value: 45 },
    { day: 'الثلاثاء', value: 78 },
    { day: 'الأربعاء', value: 62 },
    { day: 'الخميس', value: 92 },
    { day: 'الجمعة', value: 70 },
  ];

  readonly recentOrders = [
    {
      id: '#ORD-1048',
      customer: 'أحمد محمد',
      date: '13 ديسمبر 2026',
      amount: '1,250 ج.م.',
      status: 'مكتمل',
      statusType: 'success',
    },
    {
      id: '#ORD-1047',
      customer: 'سارة علي',
      date: '13 ديسمبر 2026',
      amount: '850 ج.م.',
      status: 'قيد التجهيز',
      statusType: 'warning',
    },
    {
      id: '#ORD-1046',
      customer: 'محمد محمود',
      date: '12 ديسمبر 2026',
      amount: '2,100 ج.م.',
      status: 'تم الشحن',
      statusType: 'info',
    },
    {
      id: '#ORD-1045',
      customer: 'نور أحمد',
      date: '12 ديسمبر 2026',
      amount: '475 ج.م.',
      status: 'ملغي',
      statusType: 'danger',
    },
  ] as const;

  setActiveNav(id: string): void {
    this.activeNav.set(id);
  }

  refreshDashboard(): void {
    this.refreshMessage.set('تم تحديث العرض التجريبي');
  }
}