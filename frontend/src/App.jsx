import { Link, Routes, Route } from 'react-router-dom';
import NavBar from './components/NavBar.jsx';
import Home from './pages/Home.jsx';
import Jobs from './pages/Jobs.jsx';
import Login from './pages/Login.jsx';
import Signup from './pages/Signup.jsx';
import MyApplications from './pages/MyApplications.jsx';
import PostJob from './pages/PostJob.jsx';
import Applicants from './pages/Applicants.jsx';

export default function App() {
  return (
    <>
      <NavBar />
      <Routes>
        <Route path="/" element={<Home />} />
        <Route path="/jobs" element={<Jobs />} />
        <Route path="/login" element={<Login />} />
        <Route path="/signup" element={<Signup />} />
        <Route path="/applications" element={<MyApplications />} />
        <Route path="/post-job" element={<PostJob />} />
        <Route path="/jobs/:jobId/applicants" element={<Applicants />} />
        <Route
          path="*"
          element={
            <div className="container">
              <div className="card">
                <h2>Page not found</h2>
                <p className="muted">The page you requested does not exist.</p>
                <Link to="/" className="btn">Go Home</Link>
              </div>
            </div>
          }
        />
      </Routes>
    </>
  );
}
