import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import ProtectedRoute from '../routes/ProtectedRoute';
import AdminRoute from '../routes/AdminRoute';

const auth = { isAuthenticated: false, isAdmin: false, loading: false };
vi.mock('../context/AuthContext', () => ({ useAuth: () => auth }));

function renderAt(element, path = '/secret') {
  return render(
    <MemoryRouter initialEntries={[path]}>
      <Routes>
        <Route path="/login" element={<div>Login page</div>} />
        <Route path="/secret" element={element} />
      </Routes>
    </MemoryRouter>,
  );
}

beforeEach(() => Object.assign(auth, { isAuthenticated: false, isAdmin: false, loading: false }));

describe('ProtectedRoute', () => {
  it('redirects anonymous visitors to login', () => {
    renderAt(<ProtectedRoute><div>Secret</div></ProtectedRoute>);
    expect(screen.getByText('Login page')).toBeInTheDocument();
    expect(screen.queryByText('Secret')).not.toBeInTheDocument();
  });

  it('shows the page to logged-in users', () => {
    auth.isAuthenticated = true;
    renderAt(<ProtectedRoute><div>Secret</div></ProtectedRoute>);
    expect(screen.getByText('Secret')).toBeInTheDocument();
  });
});

describe('AdminRoute', () => {
  it('redirects anonymous visitors to login', () => {
    renderAt(<AdminRoute><div>Admin area</div></AdminRoute>);
    expect(screen.getByText('Login page')).toBeInTheDocument();
  });

  it('blocks normal users', () => {
    auth.isAuthenticated = true;
    renderAt(<AdminRoute><div>Admin area</div></AdminRoute>);
    expect(screen.getByText('Admins only')).toBeInTheDocument();
    expect(screen.queryByText('Admin area')).not.toBeInTheDocument();
  });

  it('lets admins in', () => {
    auth.isAuthenticated = true;
    auth.isAdmin = true;
    renderAt(<AdminRoute><div>Admin area</div></AdminRoute>);
    expect(screen.getByText('Admin area')).toBeInTheDocument();
  });
});
