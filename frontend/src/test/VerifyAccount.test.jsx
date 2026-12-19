import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import VerifyAccount from '../pages/public/VerifyAccount';

const { svc, setUser } = vi.hoisted(() => ({
  svc: { verifyEmail: vi.fn(), verifyPhone: vi.fn(), resendOtp: vi.fn() },
  setUser: vi.fn(),
}));
const toast = { success: vi.fn(), error: vi.fn(), info: vi.fn() };
vi.mock('../services', () => ({ authService: svc }));
vi.mock('../context/AuthContext', () => ({ useAuth: () => ({ setUser, isAuthenticated: false }) }));
vi.mock('../context/ToastContext', () => ({ useToast: () => toast }));

const state = { email: 'asha@example.com', maskedEmail: 'a***@example.com', maskedPhone: '+91 ******3210' };
const setup = (s = state) => render(
  <MemoryRouter initialEntries={[{ pathname: '/verify', state: s }]}>
    <Routes>
      <Route path="/verify" element={<VerifyAccount />} />
      <Route path="/dashboard" element={<div>dashboard</div>} />
      <Route path="/login" element={<div>login page</div>} />
    </Routes>
  </MemoryRouter>,
);

describe('VerifyAccount', () => {
  beforeEach(() => { vi.clearAllMocks(); sessionStorage.clear(); });

  it('goes to login when there is no pending sign-up', () => {
    setup(null);
    expect(screen.getByText('login page')).toBeInTheDocument();
  });

  it('shows masked targets and keeps Verify disabled until 6 digits are typed', () => {
    setup();
    expect(screen.getByText('a***@example.com')).toBeInTheDocument();
    expect(screen.getByText('+91 ******3210')).toBeInTheDocument();
    const [verifyEmail] = screen.getAllByRole('button', { name: 'Verify' });
    expect(verifyEmail).toBeDisabled();
    fireEvent.change(screen.getByLabelText('Email code code'), { target: { value: '12ab34' } });
    expect(screen.getByLabelText('Email code code')).toHaveValue('1234');
  });

  it('shows only the email box when no SMS was sent', () => {
    setup({ email: 'asha@example.com', maskedEmail: 'a***@example.com' });
    expect(screen.queryByLabelText('SMS code code')).not.toBeInTheDocument();
    expect(screen.getAllByRole('button', { name: 'Verify' })).toHaveLength(1);
  });

  it('logs in after the last code is verified', async () => {
    svc.verifyEmail.mockResolvedValue({ emailVerified: true, phoneVerified: false, completed: false });
    svc.verifyPhone.mockResolvedValue({ emailVerified: true, phoneVerified: true, completed: true, user: { fullName: 'Asha Rao' } });
    setup();
    fireEvent.change(screen.getByLabelText('Email code code'), { target: { value: '123456' } });
    fireEvent.click(screen.getAllByRole('button', { name: 'Verify' })[0]);
    expect(await screen.findByText('Verified')).toBeInTheDocument();
    expect(setUser).not.toHaveBeenCalled();

    fireEvent.change(screen.getByLabelText('SMS code code'), { target: { value: '654321' } });
    fireEvent.click(screen.getByRole('button', { name: 'Verify' }));
    await waitFor(() => expect(setUser).toHaveBeenCalledWith({ fullName: 'Asha Rao' }));
    expect(svc.verifyPhone).toHaveBeenCalledWith('asha@example.com', '654321');
    expect(await screen.findByText('dashboard')).toBeInTheDocument();
  });

  it('shows the server error for a wrong code', async () => {
    svc.verifyEmail.mockRejectedValue({ response: { status: 400, data: { message: 'Incorrect code. 4 tries left.' } } });
    setup();
    fireEvent.change(screen.getByLabelText('Email code code'), { target: { value: '000000' } });
    fireEvent.click(screen.getAllByRole('button', { name: 'Verify' })[0]);
    expect(await screen.findByText('Incorrect code. 4 tries left.')).toBeInTheDocument();
  });
});
