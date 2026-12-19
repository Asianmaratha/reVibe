import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import Register from '../pages/public/Register';

const { register } = vi.hoisted(() => ({ register: vi.fn() }));
const toast = { success: vi.fn(), error: vi.fn(), info: vi.fn() };
vi.mock('../context/AuthContext', () => ({ useAuth: () => ({ register, isAuthenticated: false }) }));
vi.mock('../context/ToastContext', () => ({ useToast: () => toast }));

const setup = () => render(
  <MemoryRouter initialEntries={['/register']}>
    <Routes>
      <Route path="/register" element={<Register />} />
      <Route path="/verify" element={<div>verify page</div>} />
    </Routes>
  </MemoryRouter>,
);

const fill = (phone) => {
  fireEvent.change(screen.getByLabelText('Full name'), { target: { value: 'Asha Rao' } });
  fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'asha@example.com' } });
  fireEvent.change(screen.getByLabelText('Mobile number (optional)'), { target: { value: phone } });
  fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'Passw0rd1' } });
  fireEvent.change(screen.getByLabelText('Confirm password'), { target: { value: 'Passw0rd1' } });
  fireEvent.click(screen.getByRole('button', { name: /create account/i }));
};

describe('Register form', () => {
  beforeEach(() => { register.mockReset(); });

  it('lets you sign up without a mobile number', async () => {
    register.mockResolvedValue({ email: 'asha@example.com', maskedEmail: 'a***@example.com' });
    setup();
    fill('');
    expect(await screen.findByText('verify page')).toBeInTheDocument();
    expect(register).toHaveBeenCalledWith(expect.objectContaining({ phone: undefined }));
  });

  it('rejects an invalid mobile number', async () => {
    setup();
    fill('12345');
    expect(await screen.findByText('Enter a valid 10-digit Indian mobile number')).toBeInTheDocument();
    expect(register).not.toHaveBeenCalled();
  });

  it('sends the codes and moves to the verify page', async () => {
    register.mockResolvedValue({ email: 'asha@example.com', maskedEmail: 'a***@example.com', maskedPhone: '+91 ******3210' });
    setup();
    fill('9876543210');
    expect(await screen.findByText('verify page')).toBeInTheDocument();
    expect(register).toHaveBeenCalledWith(expect.objectContaining({ phone: '9876543210', email: 'asha@example.com' }));
  });
});
