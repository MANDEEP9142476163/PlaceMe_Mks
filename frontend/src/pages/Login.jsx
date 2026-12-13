import { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { auth } from '../services/api';

export default function Login() {
  const [email, setEmail] = useState('priya@c2c.io');
  const [password, setPassword] = useState('pass1234');
  const [err, setErr] = useState(null);
  const [busy, setBusy] = useState(false);
  const nav = useNavigate();

  const submit = async (e) => {
    e.preventDefault();
    setErr(null);
    setBusy(true);
    try {
      const r = await auth.login({ email, password });
      localStorage.setItem('token', r.token);
      localStorage.setItem('fullName', r.fullName);
      localStorage.setItem('role', r.role);
      nav('/jobs');
    } catch (e) {
      setErr(e.response?.data?.error || 'Login failed');
    } finally {
      setBusy(false);
    }
  };

  return (
    <form className="form card" onSubmit={submit}>
      <div style={{ textAlign: 'center', marginBottom: 20 }}>
        <img src="/seal.svg" alt="Campus 2 Corporate" height="110" />
        <h2 style={{ margin: '14px 0 0' }}>Welcome back</h2>
      </div>
      <input value={email} onChange={e => setEmail(e.target.value)} type="email" placeholder="Email" required />
      <input value={password} onChange={e => setPassword(e.target.value)} type="password" placeholder="Password" required />
      {err && <p style={{ color: 'crimson' }}>{err}</p>}
      <button type="submit" disabled={busy}>{busy ? 'Signing in…' : 'Login'}</button>
      <p className="muted" style={{ marginTop: 10 }}>
        New here? <Link to="/signup">Create an account</Link>
      </p>
    </form>
  );
}
