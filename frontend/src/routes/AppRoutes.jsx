import { lazy, Suspense } from 'react';
import { Route, Routes } from 'react-router-dom';
import PublicLayout from '../layouts/PublicLayout';
import { AdminArea, SellerArea, UserArea } from '../layouts/areas';
import ProtectedRoute from './ProtectedRoute';
import AdminRoute from './AdminRoute';
import LoadingSpinner from '../components/common/LoadingSpinner';

import Home from '../pages/public/Home';
import Explore from '../pages/public/Explore';
import ProductDetails from '../pages/public/ProductDetails';
import Categories from '../pages/public/Categories';
import About from '../pages/public/About';
import Contact from '../pages/public/Contact';
import Login from '../pages/public/Login';
import Register from '../pages/public/Register';
import VerifyAccount from '../pages/public/VerifyAccount';
import SellerProfile from '../pages/public/SellerProfile';
import NotFound from '../pages/public/NotFound';

// Dashboards load their code only when opened (keeps the first page fast; they also contain the charts library).
const UserDashboard = lazy(() => import('../pages/user/UserDashboard'));
const Profile = lazy(() => import('../pages/user/Profile'));
const Settings = lazy(() => import('../pages/user/Settings'));
const MyListings = lazy(() => import('../pages/user/MyListings'));
const ListingForm = lazy(() => import('../pages/user/ListingForm'));
const Orders = lazy(() => import('../pages/user/Orders'));
const MyReviews = lazy(() => import('../pages/user/MyReviews'));
const Wishlist = lazy(() => import('../pages/user/Wishlist'));
const Notifications = lazy(() => import('../pages/user/Notifications'));

const SellerOverview = lazy(() => import('../pages/seller/SellerOverview'));
const SellerListings = lazy(() => import('../pages/seller/SellerListings'));
const PendingOrders = lazy(() => import('../pages/seller/PendingOrders'));
const SalesAnalytics = lazy(() => import('../pages/seller/SalesAnalytics'));
const ListingPerformance = lazy(() => import('../pages/seller/ListingPerformance'));
const SellerReviews = lazy(() => import('../pages/seller/SellerReviews'));
const ListingHistory = lazy(() => import('../pages/seller/ListingHistory'));

const AdminOverview = lazy(() => import('../pages/admin/AdminOverview'));
const AdminUsers = lazy(() => import('../pages/admin/AdminUsers'));
const AdminProducts = lazy(() => import('../pages/admin/AdminProducts'));
const AdminOrders = lazy(() => import('../pages/admin/AdminOrders'));
const AdminReviews = lazy(() => import('../pages/admin/AdminReviews'));
const AdminReports = lazy(() => import('../pages/admin/AdminReports'));
const AdminAnalytics = lazy(() => import('../pages/admin/AdminAnalytics'));
const AdminMessages = lazy(() => import('../pages/admin/AdminMessages'));

export default function AppRoutes() {
  return (
    <Suspense fallback={<LoadingSpinner fullPage />}>
      <Routes>
        <Route element={<PublicLayout />}>
          <Route path="/" element={<Home />} />
          <Route path="/explore" element={<Explore />} />
          <Route path="/search" element={<Explore />} />
          <Route path="/listings/:id" element={<ProductDetails />} />
          <Route path="/sellers/:id" element={<SellerProfile />} />
          <Route path="/categories" element={<Categories />} />
          <Route path="/about" element={<About />} />
          <Route path="/contact" element={<Contact />} />
          <Route path="/login" element={<Login />} />
          <Route path="/register" element={<Register />} />
          <Route path="/verify" element={<VerifyAccount />} />
          <Route path="*" element={<NotFound />} />
        </Route>

        <Route element={<ProtectedRoute><UserArea /></ProtectedRoute>}>
          <Route path="/dashboard" element={<UserDashboard />} />
          <Route path="/profile" element={<Profile />} />
          <Route path="/settings" element={<Settings />} />
          <Route path="/my-listings" element={<MyListings />} />
          <Route path="/listings/new" element={<ListingForm />} />
          <Route path="/listings/:id/edit" element={<ListingForm />} />
          <Route path="/orders/sales" element={<Orders mode="sales" />} />
          <Route path="/orders/purchases" element={<Orders mode="purchases" />} />
          <Route path="/my-reviews" element={<MyReviews />} />
          <Route path="/wishlist" element={<Wishlist />} />
          <Route path="/notifications" element={<Notifications />} />
        </Route>

        <Route element={<ProtectedRoute><SellerArea /></ProtectedRoute>}>
          <Route path="/seller" element={<SellerOverview />} />
          <Route path="/seller/active" element={<SellerListings mode="active" />} />
          <Route path="/seller/sold" element={<SellerListings mode="sold" />} />
          <Route path="/seller/pending" element={<PendingOrders />} />
          <Route path="/seller/analytics" element={<SalesAnalytics />} />
          <Route path="/seller/performance" element={<ListingPerformance />} />
          <Route path="/seller/reviews" element={<SellerReviews />} />
          <Route path="/seller/history" element={<ListingHistory />} />
        </Route>

        <Route element={<AdminRoute><AdminArea /></AdminRoute>}>
          <Route path="/admin" element={<AdminOverview />} />
          <Route path="/admin/users" element={<AdminUsers />} />
          <Route path="/admin/products" element={<AdminProducts mode="all" />} />
          <Route path="/admin/moderation" element={<AdminProducts mode="flagged" />} />
          <Route path="/admin/orders" element={<AdminOrders />} />
          <Route path="/admin/reviews" element={<AdminReviews />} />
          <Route path="/admin/reports" element={<AdminReports />} />
          <Route path="/admin/analytics" element={<AdminAnalytics />} />
          <Route path="/admin/messages" element={<AdminMessages />} />
        </Route>
      </Routes>
    </Suspense>
  );
}
