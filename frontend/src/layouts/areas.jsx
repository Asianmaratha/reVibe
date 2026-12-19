import {
  Bell, BarChart3, BookHeart, ClipboardList, FileClock, Flag, Gauge, Heart, LayoutDashboard, ListChecks, MessageSquare, PackageCheck,
  PackageSearch, PlusCircle, Receipt, Settings, ShieldAlert, ShoppingBag, Star, Store, TrendingUp, User, Users,
} from 'lucide-react';
import DashboardLayout from './DashboardLayout';

const userSections = [
  { title: 'Account', items: [
    { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard, end: true },
    { to: '/notifications', label: 'Notifications', icon: Bell },
    { to: '/profile', label: 'My profile', icon: User },
    { to: '/settings', label: 'Account settings', icon: Settings },
  ] },
  { title: 'Selling', items: [
    { to: '/my-listings', label: 'My listings', icon: ListChecks },
    { to: '/listings/new', label: 'Add new listing', icon: PlusCircle },
    { to: '/orders/sales', label: 'My orders', icon: ClipboardList },
    { to: '/seller', label: 'Seller hub', icon: Store },
  ] },
  { title: 'Buying', items: [
    { to: '/orders/purchases', label: 'My purchases', icon: ShoppingBag },
    { to: '/wishlist', label: 'Wishlist', icon: Heart },
    { to: '/my-reviews', label: 'My reviews', icon: Star },
  ] },
];

const sellerSections = [
  { title: 'Seller hub', items: [
    { to: '/seller', label: 'Overview', icon: Gauge, end: true },
    { to: '/seller/active', label: 'Active listings', icon: PackageSearch },
    { to: '/seller/sold', label: 'Sold products', icon: PackageCheck },
    { to: '/seller/pending', label: 'Pending orders', icon: Receipt },
  ] },
  { title: 'Insights', items: [
    { to: '/seller/analytics', label: 'Sales analytics', icon: TrendingUp },
    { to: '/seller/performance', label: 'Listing performance', icon: BarChart3 },
    { to: '/seller/reviews', label: 'Reviews & ratings', icon: Star },
    { to: '/seller/history', label: 'Listing history', icon: FileClock },
  ] },
  { items: [{ to: '/dashboard', label: 'Back to my account', icon: LayoutDashboard }] },
];

const adminSections = [
  { title: 'Admin', items: [
    { to: '/admin', label: 'Overview', icon: Gauge, end: true },
    { to: '/admin/analytics', label: 'Platform analytics', icon: BarChart3 },
  ] },
  { title: 'Manage', items: [
    { to: '/admin/users', label: 'Users', icon: Users },
    { to: '/admin/products', label: 'Products', icon: PackageSearch },
    { to: '/admin/moderation', label: 'Listing moderation', icon: ShieldAlert },
    { to: '/admin/orders', label: 'Orders', icon: ClipboardList },
    { to: '/admin/reviews', label: 'Reviews', icon: BookHeart },
    { to: '/admin/reports', label: 'Suspicious reports', icon: Flag },
    { to: '/admin/messages', label: 'Contact messages', icon: MessageSquare },
  ] },
];

export const UserArea = () => <DashboardLayout title="My account" sections={userSections} />;
export const SellerArea = () => <DashboardLayout title="Seller hub" sections={sellerSections} />;
export const AdminArea = () => <DashboardLayout title="Admin panel" sections={adminSections} />;
