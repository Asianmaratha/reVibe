import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, waitFor, act } from '@testing-library/react';
import { NotificationProvider, useNotifications } from '../context/NotificationContext';

const { svc, toast } = vi.hoisted(() => ({
  svc: { unreadCount: vi.fn(), list: vi.fn(), markRead: vi.fn(), markAllRead: vi.fn() },
  toast: { success: vi.fn(), error: vi.fn(), info: vi.fn() },
}));
vi.mock('../services', () => ({ notificationService: svc }));
vi.mock('../context/AuthContext', () => ({ useAuth: () => ({ user: { id: 1 } }) }));
vi.mock('../context/ToastContext', () => ({ useToast: () => toast }));

const note = (id, read, type = 'ORDER_PLACED', title = 'Order placed') => ({
  id, type, title, message: `Message ${id}`, link: '/orders/purchases', read, createdAt: new Date().toISOString(),
});
const page = (content) => ({ content, page: 0, size: 8, totalElements: content.length, totalPages: 1 });

function Probe() {
  const { unread, items } = useNotifications();
  return <div><span data-testid="unread">{unread}</span><span data-testid="count">{items.length}</span></div>;
}
const setup = () => render(<NotificationProvider><Probe /></NotificationProvider>);

beforeEach(() => { vi.clearAllMocks(); });

describe('NotificationProvider', () => {
  it('loads the unread count and only summarises old notifications', async () => {
    svc.unreadCount.mockResolvedValue({ count: 2 });
    svc.list.mockResolvedValue(page([note(2, false), note(1, false)]));
    setup();
    await waitFor(() => expect(screen.getByTestId('unread')).toHaveTextContent('2'));
    expect(screen.getByTestId('count')).toHaveTextContent('2');
    expect(toast.info).toHaveBeenCalledWith('You have 2 unread notifications.');
    expect(toast.success).not.toHaveBeenCalled();
  });

  it('shows a pop-up alert when a new notification arrives', async () => {
    svc.unreadCount.mockResolvedValue({ count: 0 });
    svc.list.mockResolvedValue(page([note(1, true)]));
    setup();
    await waitFor(() => expect(svc.list).toHaveBeenCalledTimes(1));
    await waitFor(() => expect(screen.getByTestId('count')).toHaveTextContent('1'));

    svc.unreadCount.mockResolvedValue({ count: 1 });
    svc.list.mockResolvedValue(page([note(2, false, 'ORDER_SHIPPED', 'Order shipped'), note(1, true)]));
    await act(async () => { window.dispatchEvent(new Event('revibe:notifications-changed')); });

    await waitFor(() => expect(toast.success).toHaveBeenCalledWith('Order shipped: Message 2'));
    expect(screen.getByTestId('unread')).toHaveTextContent('1');
  });

  it('uses an error alert for cancelled orders', async () => {
    svc.unreadCount.mockResolvedValue({ count: 0 });
    svc.list.mockResolvedValue(page([note(1, true)]));
    setup();
    await waitFor(() => expect(screen.getByTestId('count')).toHaveTextContent('1'));

    svc.unreadCount.mockResolvedValue({ count: 1 });
    svc.list.mockResolvedValue(page([note(2, false, 'ORDER_CANCELLED', 'Order cancelled'), note(1, true)]));
    await act(async () => { window.dispatchEvent(new Event('revibe:notifications-changed')); });
    await waitFor(() => expect(toast.error).toHaveBeenCalledWith('Order cancelled: Message 2'));
  });

  it('does not repeat an alert it already showed', async () => {
    svc.unreadCount.mockResolvedValue({ count: 0 });
    svc.list.mockResolvedValue(page([note(1, true)]));
    setup();
    await waitFor(() => expect(screen.getByTestId('count')).toHaveTextContent('1'));

    svc.unreadCount.mockResolvedValue({ count: 1 });
    svc.list.mockResolvedValue(page([note(2, false, 'NEW_ORDER', 'New order received'), note(1, true)]));
    await act(async () => { window.dispatchEvent(new Event('revibe:notifications-changed')); });
    await waitFor(() => expect(toast.success).toHaveBeenCalledTimes(1));
    await act(async () => { window.dispatchEvent(new Event('revibe:notifications-changed')); });
    await waitFor(() => expect(svc.list.mock.calls.length).toBeGreaterThan(2));
    expect(toast.success).toHaveBeenCalledTimes(1);
  });
});
