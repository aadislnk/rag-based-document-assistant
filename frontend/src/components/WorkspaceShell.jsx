import { Link, NavLink, useNavigate } from "react-router-dom";
import { useAuth } from "../features/auth/AuthContext";

const navigation = [
  { to: "/documents", label: "Upload", icon: "M6 2h8l5 5v15H6a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2z M14 2v5h5 M8 12h8 M8 16h8" },
  { to: "/qa", label: "Chat", icon: "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z M9.6 9a2.5 2.5 0 1 1 4.2 1.8c-1.1 1-1.8 1.2-1.8 2.7 M12 17h.01" },
];

export default function WorkspaceShell({
  children,
  contentClassName = "",
}) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate("/login", { replace: true });
  };

  return (
    <div className="app-shell">
      <header className="app-header">
        <Link className="wordmark" to="/documents" aria-label="AskMyDocs home">
          <span className="brand-mark" aria-hidden="true"><i /><i /></span>
          <span>AskMyDocs</span>
        </Link>
        <nav className="top-nav" aria-label="Main navigation">
          {navigation.map((item) => (
            <NavLink
              end
              className={({ isActive }) => `top-nav-link${isActive ? " is-active" : ""}`}
              to={item.to}
              key={item.to}
            >
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d={item.icon} />
              </svg>
              <span>{item.label}</span>
            </NavLink>
          ))}
        </nav>
        <div className="app-header-account">
          <span className="account-avatar" title={user?.fullName || "Account"} aria-hidden="true">
            {user?.fullName?.trim()?.[0]?.toUpperCase() || "A"}
          </span>
          <span className="account-identity">
            <strong title={user?.fullName}>{user?.fullName || "Your account"}</strong>
          </span>
          <button
            className="logout-button"
            type="button"
            onClick={handleLogout}
            aria-label="Log out"
            title="Log out"
          >
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M10 4H5v16h5 M14 8l4 4-4 4 M8 12h10" />
            </svg>
          </button>
        </div>
      </header>
      <div className={`workspace-content ${contentClassName}`.trim()}>
        {children}
      </div>
    </div>
  );
}
