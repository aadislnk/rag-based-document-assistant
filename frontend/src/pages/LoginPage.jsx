
import { useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../features/auth/AuthContext";

function LoginPage() {
  const { login } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();

  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (event) => {
    event.preventDefault();

    setError("");
    setSubmitting(true);

    try {
      await login({ email, password });
      navigate("/documents", { replace: true });
    } catch (err) {
      setError(err.message || "Login failed. Please try again.");
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="auth-shell">
      <main className="auth-main">
        <div className="auth-content">
          <Link className="wordmark auth-wordmark" to="/login" aria-label="AskMyDocs">
            <span className="brand-mark" aria-hidden="true"><i /><i /></span>
            <span>AskMyDocs</span>
          </Link>
          <section className="auth-card" aria-labelledby="login-heading">
            <h1 id="login-heading">Welcome back</h1>
            {location.state?.message && <p className="feedback feedback-success" role="status">{location.state.message}</p>}

            <form className="auth-form" onSubmit={handleSubmit}>
              <div className="auth-field">
                <label htmlFor="email">Email</label>
                <input
                  id="email"
                  type="email"
                  value={email}
                  onChange={(event) => setEmail(event.target.value)}
                  placeholder="you@example.com"
                  required
                />
              </div>

              <div className="auth-field">
                <label htmlFor="password">Password</label>
                <input
                  id="password"
                  type="password"
                  value={password}
                  onChange={(event) => setPassword(event.target.value)}
                  placeholder="Enter your password"
                  required
                />
              </div>

              {error && <p className="auth-error" role="alert">{error}</p>}

              <button className="button button-primary auth-submit" type="submit" disabled={submitting}>
                {submitting ? "Logging in..." : "Log in"}
              </button>
            </form>

            <p className="auth-switch">
              Don&apos;t have an account? <Link to="/register">Create one</Link>
            </p>
          </section>
        </div>
      </main>
    </div>
  );
}

export default LoginPage;
