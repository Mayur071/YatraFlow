
import { createContext } from "react";
import type { CurrentUserResponse, LoginRequest } from "../services/authServices";

export interface AuthContextType {
    user: CurrentUserResponse | null;
    isAuthenticated: boolean;
    isLoading: boolean;
    login: (payload: LoginRequest) => Promise<void>;
    logout: () => Promise<void>;
    refreshUser: () => Promise<void>;
}

export const AuthContext = createContext<AuthContextType | undefined>(
    undefined
);
