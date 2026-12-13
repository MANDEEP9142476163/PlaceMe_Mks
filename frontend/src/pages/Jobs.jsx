import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { jobs as jobsApi, applications } from '../services/api';

export default function Jobs() {
  const [list, setList] = useState([]);
  const [appliedIds, setAppliedIds] = useState(new Set());
  const [filter, setFilter] = useState('');
  const [msg, setMsg] = useState(null);
  const [err, setErr] = useState(null);
  const token = localStorage.getItem('token');
  const role = localStorage.getItem('role');

  useEffect(() => {
    jobsApi.list()
      .then(setList)
      .catch(e => setErr(e.response?.data?.error || 'Could not load jobs'));
    if (token && role === 'STUDENT') {
      applications.mine()
        .then(items => setAppliedIds(new Set(items.map(a => a.job?.id).filter(Boolean))))
        .catch(() => {});
    }
  }, [token, role]);

  const apply = async (id) => {
    setMsg(null);
    setErr(null);
    try {
      await applications.apply(id);
      setAppliedIds(prev => new Set([...prev, id]));
      setMsg('Applied!');
    } catch (e) {
      setErr(e.response?.data?.error || 'Could not apply');
    }
  };

  const visible = list.filter(j =>
    (j.title + j.company + (j.skills || '')).toLowerCase().includes(filter.toLowerCase()));

  return (
    <div className="container">
      <h2>Open positions</h2>
      <input placeholder="Search by title, company, skill…"
             value={filter} onChange={e => setFilter(e.target.value)} />
      {msg && <p style={{ color: 'green' }}>{msg}</p>}
      {err && <p style={{ color: 'crimson' }}>{err}</p>}
      {!err && visible.length === 0 && <p className="muted">No matching jobs found.</p>}
      {visible.map(j => (
        <div className="card" key={j.id}>
          <h3>{j.title} <span className="muted">· {j.company}</span></h3>
          <p>{j.description}</p>
          <p>
            {(j.skills || '').split(',').filter(Boolean).map((s, idx) =>
              <span className="badge" key={`${s.trim()}-${idx}`}>{s.trim()}</span>)}
          </p>
          <p className="muted">
            Min CGPA: {j.minCgpa ?? '-'} · CTC: ₹{j.ctcLakhs ?? '-'}L
          </p>
          {token && role === 'STUDENT' && (
            <button onClick={() => apply(j.id)} disabled={appliedIds.has(j.id)}>
              {appliedIds.has(j.id) ? 'Applied' : 'Apply'}
            </button>
          )}
          {token && (role === 'RECRUITER' || role === 'ADMIN') && (
            <Link to={`/jobs/${j.id}/applicants`} className="btn"
                  style={{ display: 'inline-block' }}>
              View applicants
            </Link>
          )}
        </div>
      ))}
    </div>
  );
}
