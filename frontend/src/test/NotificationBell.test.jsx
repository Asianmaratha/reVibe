import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import NotificationBell from '../components/notifications/NotificationBell';

const state = { unread: 0, items: [], markRead: vi.fn(), markAllRead: vi.fn() };
vi.mock('../context/NotificationContext', () => ({ useNotifications: () => state }));

const n = (id, read) => ({ id, type: 'ORDER_SHIPPED', title: 'Order shipped', message: 'Your order is on its way.',
  link: '/orders/purchases', read, createdAt: new Date().toISOString() });
const setup = () => render(<MemoryRouter><NotificationBell /></MemoryRouter>);

beforeEach(() => {
  vi.clearAllMocks();
  Object.assign(state, { unread: 0, items: [] });
});

describe('NotificationBell', () => {
  it('shows no badge when everything is read', () => {
    setup();
    expect(screen.queryByText('9+')).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Notifications' })).toBeInTheDocument();
  });

  it('shows the unread count on the bell, capped at 9+', () => {
    state.unread = 3;
    const { unmount } = setup();
    expect(screen.getByText('3')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Notifications, 3 unread' })).toBeInTheDocument();
    unmount();
    state.unread = 25;
    setup();
    expect(screen.getByText('9+')).toBeInTheDocument();
  });

  it('opens the panel and lists the latest notifications', () => {
    state.unread = 1;
    state.items = [n(2, false), n(1, true)];
    setup();
    fireEvent.click(screen.getByRole('button', { name: /Notifications/ }));
    expect(screen.getAllByText('Order shipped')).toHaveLength(2);
    expect(screen.getByRole('link', { name: 'See all notifications' })).toHaveAttribute('href', '/notifications');
  });

  it('marks a notification as read when it is clicked', () => {
    state.unread = 1;
    state.items = [n(2, false)];
    setup();
    fireEvent.click(screen.getByRole('button', { name: /Notifications/ }));
    fireEvent.click(screen.getByText('Order shipped'));
    expect(state.markRead).toHaveBeenCalledWith(2);
  });

  it('can mark all as read, and shows a friendly empty state', () => {
    state.unread = 2;
    state.items = [n(2, false), n(1, false)];
    const { unmount } = setup();
    fireEvent.click(screen.getByRole('button', { name: /Notifications/ }));
    fireEvent.click(screen.getByRole('button', { name: /Mark all as read/ }));
    expect(state.markAllRead).toHaveBeenCalled();
    unmount();

    Object.assign(state, { unread: 0, items: [] });
    setup();
    fireEvent.click(screen.getByRole('button', { name: 'Notifications' }));
    expect(screen.getByText('You are all caught up.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Mark all as read/ })).toBeDisabled();
  });
});
