import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { applications } from '../services/api';

export default function MyApplications() {
  const [list, setList] = useState([]);
  const [err, setErr] = useState(null);
  const token = localStorage.getItem('token');
  const role = localStorage.getItem('role');

  useEffect(() => {
    if (!token || role !== 'STUDENT') return;
    applications.mine()
      .then(setList)
      .catch(e => setErr(e.response?.data?.error || 'Could not load applications'));
  }, [token, role]);

  if (!token || role !== 'STUDENT') {
    return (
      <div className="container">
        <div className="card">
          <h2>My applications</h2>
          <p className="muted">Please <Link to="/login">login</Link> as a student to view your applications.</p>
        </div>
      </div>
    );
  }

  return (
    <div className="container">
      <h2>My applications</h2>
      {err && <p style={{ color: 'crimson' }}>{err}</p>}
      {!err && list.length === 0 && <p className="muted">You haven't applied anywhere yet.</p>}
      {list.map(a => (
        <div className="card" key={a.id}>
          <h3>{a.job?.title} · {a.job?.company}</h3>
          <p>Status: <span className="badge">{a.status}</span></p>
          <p className="muted">Applied: {new Date(a.appliedAt).toLocaleString()}</p>
        </div>
      ))}
    </div>
  );
}
