import { Routes } from '@angular/router';
import { roleGuard } from './core/guards/role.guard';
import { Role } from './models';

/** L'ADMIN a accès à toutes les pages protégées */
const roles = (...r: Role[]): { roles: Role[] } => ({ roles: [...r, 'ADMIN'] });

export const routes: Routes = [
  // ===== Public =====
  { path: '', loadComponent: () => import('./pages/public/home').then((m) => m.HomePage), title: 'FoodExpress' },
  {
    path: 'restos',
    loadComponent: () => import('./pages/public/restaurant-list').then((m) => m.RestaurantListPage),
    title: 'Restaurants · FoodExpress',
  },
  {
    path: 'restos/:id',
    loadComponent: () => import('./pages/public/restaurant-detail').then((m) => m.RestaurantDetailPage),
    title: 'Menu · FoodExpress',
  },

  // ===== Tous les connectés =====
  {
    path: 'commandes/:id',
    canActivate: [roleGuard],
    data: roles('CLIENT', 'RESTAURATEUR', 'LIVREUR'),
    loadComponent: () => import('./pages/client/order-detail').then((m) => m.OrderDetailPage),
    title: 'Commande · FoodExpress',
  },
  {
    path: 'client/aide',
    canActivate: [roleGuard],
    data: roles('CLIENT'),
    loadComponent: () => import('./pages/client/aide').then((m) => m.AidePage),
    title: 'Aide · FoodExpress',
  },
  {
    path: 'client/profil',
    canActivate: [roleGuard],
    data: roles('CLIENT', 'RESTAURATEUR', 'LIVREUR'),
    loadComponent: () => import('./pages/client/profile').then((m) => m.ProfilePage),
    title: 'Mon profil · FoodExpress',
  },

  // ===== CLIENT =====
  {
    path: 'client',
    canActivate: [roleGuard],
    data: roles('CLIENT'),
    children: [
      { path: 'panier', loadComponent: () => import('./pages/client/cart').then((m) => m.CartPage), title: 'Panier · FoodExpress' },
      {
        path: 'commander',
        loadComponent: () => import('./pages/client/checkout').then((m) => m.CheckoutPage),
        title: 'Commander · FoodExpress',
      },
      {
        path: 'commandes',
        loadComponent: () => import('./pages/client/my-orders').then((m) => m.MyOrdersPage),
        title: 'Mes commandes · FoodExpress',
      },
      { path: '', redirectTo: 'commandes', pathMatch: 'full' },
    ],
  },

  // ===== RESTAURATEUR =====
  {
    path: 'restaurateur',
    canActivate: [roleGuard],
    data: roles('RESTAURATEUR'),
    children: [
      {
        path: 'restaurants',
        loadComponent: () => import('./pages/restaurateur/my-restaurants').then((m) => m.MyRestaurantsPage),
        title: 'Mes restaurants · FoodExpress',
      },
      {
        path: 'produits',
        loadComponent: () => import('./pages/restaurateur/my-products').then((m) => m.MyProductsPage),
        title: 'Mes produits · FoodExpress',
      },
      {
        path: 'commandes',
        loadComponent: () => import('./pages/restaurateur/received-orders').then((m) => m.ReceivedOrdersPage),
        title: 'Commandes reçues · FoodExpress',
      },
      {
        path: 'portefeuille',
        loadComponent: () => import('./shared/gains-page').then((m) => m.GainsPage),
        data: { titreGains: 'Portefeuille du restaurant', taux: 0.7 },
        title: 'Portefeuille · FoodExpress',
      },
      { path: '', redirectTo: 'restaurants', pathMatch: 'full' },
    ],
  },

  // ===== LIVREUR =====
  {
    path: 'livreur',
    canActivate: [roleGuard],
    data: roles('LIVREUR'),
    children: [
      {
        path: 'livraisons',
        loadComponent: () => import('./pages/livreur/my-deliveries').then((m) => m.MyDeliveriesPage),
        title: 'Mes livraisons · FoodExpress',
      },
      {
        path: 'portefeuille',
        loadComponent: () => import('./pages/livreur/wallet').then((m) => m.WalletPage),
        title: 'Mon portefeuille · FoodExpress',
      },
      { path: '', redirectTo: 'livraisons', pathMatch: 'full' },
    ],
  },

  // ===== ADMIN =====
  {
    path: 'admin',
    canActivate: [roleGuard],
    data: roles(),
    children: [
      {
        path: '',
        pathMatch: 'full',
        loadComponent: () => import('./pages/admin/dashboard').then((m) => m.DashboardPage),
        title: 'Tableau de bord · FoodExpress',
      },
      { path: 'utilisateurs', loadComponent: () => import('./pages/admin/users').then((m) => m.UsersPage), title: 'Utilisateurs · FoodExpress' },
      {
        path: 'restaurants',
        loadComponent: () => import('./pages/admin/admin-restaurants').then((m) => m.AdminRestaurantsPage),
        title: 'Restaurants · FoodExpress',
      },
      {
        // Même page que le restaurateur : l'admin voit tous les restaurants
        path: 'produits',
        loadComponent: () => import('./pages/restaurateur/my-products').then((m) => m.MyProductsPage),
        title: 'Produits · FoodExpress',
      },
      {
        path: 'commandes',
        loadComponent: () => import('./pages/admin/admin-orders').then((m) => m.AdminOrdersPage),
        title: 'Commandes · FoodExpress',
      },
      {
        path: 'commandes/nouvelle',
        loadComponent: () => import('./pages/admin/admin-new-order').then((m) => m.AdminNewOrderPage),
        title: 'Nouvelle commande · FoodExpress',
      },
      {
        path: 'annulations',
        loadComponent: () => import('./pages/admin/admin-cancellations').then((m) => m.AdminCancellationsPage),
        title: 'Annulations · FoodExpress',
      },
      {
        path: 'paiements',
        loadComponent: () => import('./pages/admin/admin-payments').then((m) => m.AdminPaymentsPage),
        title: 'Paiements · FoodExpress',
      },
      {
        path: 'livraisons',
        loadComponent: () => import('./pages/admin/admin-deliveries').then((m) => m.AdminDeliveriesPage),
        title: 'Livraisons · FoodExpress',
      },
      {
        path: 'livreurs',
        loadComponent: () => import('./pages/admin/admin-couriers').then((m) => m.AdminCouriersPage),
        title: 'Livreurs · FoodExpress',
      },
      {
        path: 'chats',
        loadComponent: () => import('./pages/admin/chats').then((m) => m.ChatsPage),
        title: 'Chats · FoodExpress',
      },
      {
        path: 'compensations',
        loadComponent: () => import('./pages/admin/compensations').then((m) => m.CompensationsPage),
        title: 'Compensations · FoodExpress',
      },
      {
        path: 'revenus',
        loadComponent: () => import('./pages/admin/revenus').then((m) => m.RevenusPage),
        title: 'Rentrées totales · FoodExpress',
      },
      {
        path: 'gains',
        loadComponent: () => import('./shared/gains-page').then((m) => m.GainsPage),
        data: { titreGains: 'EXPRESS FOOD GAINS', taux: 0.25 },
        title: 'EXPRESS FOOD GAINS · FoodExpress',
      },
      
    ],
  },

  // ===== Erreurs =====
  {
    path: 'compte-en-attente',
    loadComponent: () => import('./pages/errors/account-pending').then((m) => m.AccountPendingPage),
    title: 'Compte en attente · FoodExpress',
  },
  {
    path: 'acces-interdit',
    loadComponent: () => import('./pages/errors/forbidden').then((m) => m.ForbiddenPage),
    title: 'Accès interdit · FoodExpress',
  },
  { path: '**', loadComponent: () => import('./pages/errors/not-found').then((m) => m.NotFoundPage), title: 'Page introuvable' },
];
