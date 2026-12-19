import { describe, it, expect, vi } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import Login from '../pages/public/Login';

const login = vi.fn().mockResolvedValue({ fullName: 'Asha Rao', role: 'USER' });
const toast = { success: vi.fn(), error: vi.fn() };
vi.mock('../context/AuthContext', () => ({ useAuth: () => ({ login, isAuthenticated: false }) }));
vi.mock('../context/ToastContext', () => ({ useToast: () => toast }));

const setup = () => render(<MemoryRouter><Login /></MemoryRouter>);

describe('Login form', () => {
  it('shows validation errors and does not call the API when empty', async () => {
    setup();
    fireEvent.click(screen.getByRole('button', { name: /log in/i }));
    expect(await screen.findByText('Email is required')).toBeInTheDocument();
    expect(screen.getByText('Password is required')).toBeInTheDocument();
    expect(login).not.toHaveBeenCalled();
  });

  it('rejects an invalid email', async () => {
    setup();
    fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'nope' } });
    fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'x' } });
    fireEvent.click(screen.getByRole('button', { name: /log in/i }));
    expect(await screen.findByText('Enter a valid email address')).toBeInTheDocument();
  });

  it('submits valid credentials', async () => {
    setup();
    fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'a@b.com' } });
    fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'Passw0rd1' } });
    fireEvent.click(screen.getByRole('button', { name: /log in/i }));
    await waitFor(() => expect(login).toHaveBeenCalledWith({ email: 'a@b.com', password: 'Passw0rd1' }));
  });
});
