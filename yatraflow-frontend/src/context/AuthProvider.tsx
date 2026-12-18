
import {
    useCallback,
    useEffect,
    useRef,
    useState,
    type ReactNode,
} from "react";

import { useNavigate } from "react-router-dom";

import {
    getCurrentUser,
    loginUser,
    logoutUser,
} from "../services/authServices";

import type { LoginRequest } from "../services/authServices";

import {
    hasAuthSessionMarker,
    refreshAccessToken,
    setAuthSessionActive,
} from "../services/apiClient";

import { AuthContext } from "./AuthContext";
import type { AuthContextType } from "./AuthContext";

interface AuthProviderProps {
    children: ReactNode;
}

export const AuthProvider = ({ children }: AuthProviderProps) => {
    const navigate = useNavigate();

    const [user, setUser] = useState<AuthContextType["user"]>(null);
    const [isLoading, setIsLoading] = useState(true);
    const [sessionExpired, setSessionExpired] = useState(false);

    const verificationRef = useRef<Promise<void> | null>(null);

    // --------------------------------------------------
    // RESTORE / VERIFY EXISTING SESSION
    // --------------------------------------------------

    const verifySession = useCallback((): Promise<void> => {
        if (verificationRef.current) {
            return verificationRef.current;
        }

        const verification = (async () => {
            try {
                // Guest users should not trigger refresh requests.
                if (!hasAuthSessionMarker()) {
                    setUser(null);
                    return;
                }

                // Always validate the refresh token on page reload
                // or explicit session verification.
                const refreshed = await refreshAccessToken();

                if (!refreshed) {
                    setUser(null);
                    setSessionExpired(true);
                    return;
                }

                // Restore user after successful token refresh.
                const currentUser = await getCurrentUser();

                setUser(currentUser);
                setAuthSessionActive(true);
                setSessionExpired(false);
            } catch {
                setUser(null);
                setAuthSessionActive(false);
                setSessionExpired(true);
            } finally {
                setIsLoading(false);
            }
        })();

        verificationRef.current = verification;

        void verification.finally(() => {
            verificationRef.current = null;
        });

        return verification;
    }, []);

    // --------------------------------------------------
    // SESSION EXPIRATION EVENT
    // --------------------------------------------------

    useEffect(() => {
        const handleSessionExpired = () => {
            setUser(null);
            setSessionExpired(true);
            setIsLoading(false);
        };

        window.addEventListener(
            "auth:session-expired",
            handleSessionExpired
        );

        return () => {
            window.removeEventListener(
                "auth:session-expired",
                handleSessionExpired
            );
        };
    }, []);

    // --------------------------------------------------
    // INITIAL SESSION RESTORATION
    // --------------------------------------------------

    useEffect(() => {
        void verifySession();
    }, [verifySession]);

    // --------------------------------------------------
    // RECHECK WHEN USER RETURNS TO TAB
    // --------------------------------------------------

    useEffect(() => {
        const handleTabFocus = () => {
            if (
                document.visibilityState === "visible" &&
                hasAuthSessionMarker()
            ) {
                void verifySession();
            }
        };

        document.addEventListener(
            "visibilitychange",
            handleTabFocus
        );

        window.addEventListener("focus", handleTabFocus);

        return () => {
            document.removeEventListener(
                "visibilitychange",
                handleTabFocus
            );

            window.removeEventListener(
                "focus",
                handleTabFocus
            );
        };
    }, [verifySession]);

    // --------------------------------------------------
    // LOGIN
    // --------------------------------------------------

    const login = async (payload: LoginRequest): Promise<void> => {
        await loginUser(payload);

        // Mark session immediately after successful login.
        setAuthSessionActive(true);

        try {
            const currentUser = await getCurrentUser();

            setUser(currentUser);
            setSessionExpired(false);
        } catch (error) {
            setUser(null);
            setAuthSessionActive(false);
            throw error;
        }
    };

    // --------------------------------------------------
    // LOGOUT
    // --------------------------------------------------

    const logout = async (): Promise<void> => {
        setAuthSessionActive(false);

        try {
            await logoutUser();
        } finally {
            setUser(null);
            setSessionExpired(false);
        }
    };

    // --------------------------------------------------
    // SESSION EXPIRED MODAL ACTION
    // --------------------------------------------------

    const handleSessionExpiredLogin = () => {
        setSessionExpired(false);
        setAuthSessionActive(false);

        navigate("/sign-in", { replace: true });
    };

    // --------------------------------------------------
    // AUTH CONTEXT
    // --------------------------------------------------

    const value: AuthContextType = {
        user,
        isAuthenticated: user !== null,
        isLoading,
        login,
        logout,
        refreshUser: verifySession,
    };

    // --------------------------------------------------
    // UI
    // --------------------------------------------------

    return (
        <AuthContext.Provider value={value}>
            {children}

            {sessionExpired && (
                <div
                    className="fixed inset-0 z-[10000] flex items-center justify-center bg-black/60 p-4 backdrop-blur-sm"
                    role="presentation"
                >
                    <div
                        className="w-full max-w-md rounded-2xl border border-border bg-surface p-6 shadow-2xl"
                        role="alertdialog"
                        aria-modal="true"
                        aria-labelledby="session-expired-title"
                        aria-describedby="session-expired-description"
                    >
                        <div className="mb-4 flex h-12 w-12 items-center justify-center rounded-full bg-danger/10 text-danger">
                            <span className="text-2xl font-bold">!</span>
                        </div>

                        <h2
                            id="session-expired-title"
                            className="text-xl font-bold text-text-primary"
                        >
                            Your session has expired
                        </h2>

                        <p
                            id="session-expired-description"
                            className="mt-2 text-sm leading-6 text-text-secondary"
                        >
                            For your security, your session has ended and
                            could not be renewed. Please sign in again to
                            continue using YatraFlow.
                        </p>

                        <button
                            type="button"
                            onClick={handleSessionExpiredLogin}
                            className="mt-6 inline-flex min-h-11 w-full items-center justify-center rounded-lg bg-brand-primary px-5 py-3 text-sm font-bold text-white transition-colors hover:bg-brand-hover"
                        >
                            Sign in again
                        </button>
                    </div>
                </div>
            )}
        </AuthContext.Provider>
    );
};
