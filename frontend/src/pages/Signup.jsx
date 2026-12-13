import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { auth } from '../services/api';

export default function Signup() {
  const [form, setForm] = useState({ fullName: '', email: '', password: '', role: 'STUDENT' });
  const [err, setErr] = useState(null);
  const [busy, setBusy] = useState(false);
  const nav = useNavigate();

  const change = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  const submit = async (e) => {
    e.preventDefault();
    setErr(null);
    setBusy(true);
    try {
      const r = await auth.signup(form);
      localStorage.setItem('token', r.token);
      localStorage.setItem('fullName', r.fullName);
      localStorage.setItem('role', r.role);
      nav('/jobs');
    } catch (e) {
      setErr(e.response?.data?.error || 'Signup failed');
    } finally {
      setBusy(false);
    }
  };

  return (
    <form className="form card" onSubmit={submit}>
      <div style={{ textAlign: 'center', marginBottom: 20 }}>
        <img src="/seal.svg" alt="Campus 2 Corporate" height="110" />
        <h2 style={{ margin: '14px 0 0' }}>Join PlaceMe</h2>
      </div>
      <input value={form.fullName} onChange={change('fullName')} placeholder="Full name" required />
      <input value={form.email} onChange={change('email')} type="email" placeholder="Email" required />
      <input value={form.password} onChange={change('password')} type="password" minLength={6} placeholder="Password (min 6 chars)" required />
      <select value={form.role} onChange={change('role')}>
        <option value="STUDENT">Student</option>
        <option value="RECRUITER">Recruiter</option>
        <option value="MENTOR">Mentor</option>
      </select>
      {err && <p style={{ color: 'crimson' }}>{err}</p>}
      <button type="submit" disabled={busy}>{busy ? 'Creating account…' : 'Create account'}</button>
    </form>
  );
}
