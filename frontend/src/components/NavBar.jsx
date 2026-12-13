import { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';

export default function NavBar() {
  const nav = useNavigate();
  useLocation(); // Re-render navbar on route transitions (e.g., login/signup/logout)
  const [, setTick] = useState(0);

  useEffect(() => {
    const sync = () => setTick(t => t + 1);
    window.addEventListener('auth-changed', sync);
    window.addEventListener('storage', sync);
    return () => {
      window.removeEventListener('auth-changed', sync);
      window.removeEventListener('storage', sync);
    };
  }, []);

  const token = localStorage.getItem('token');
  const name = token ? localStorage.getItem('fullName') : null;
  const role = token ? localStorage.getItem('role') : null;
  const isStudent = role === 'STUDENT';
  const isRecruiter = role === 'RECRUITER' || role === 'ADMIN';

  const logout = () => {
    localStorage.removeItem('token');
    localStorage.removeItem('fullName');
    localStorage.removeItem('role');
    window.dispatchEvent(new Event('auth-changed'));
    nav('/login');
  };

  return (
    <div className="nav">
      <Link to="/" className="brand">
        <img src="/avatar.svg" alt="Campus 2 Corporate" />
        <span>PlaceMe</span>
      </Link>
      <div>
        <Link to="/jobs">Jobs</Link>
        {isStudent && <Link to="/applications">My Applications</Link>}
        {isRecruiter && <Link to="/post-job">Post a Job</Link>}
        {name ? (
          <button onClick={logout} style={{ marginLeft: 16 }}>
            Logout ({name} · {role})
          </button>
        ) : (
          <>
            <Link to="/login">Login</Link>
            <Link to="/signup">Sign up</Link>
          </>
        )}
      </div>
    </div>
  );
}
