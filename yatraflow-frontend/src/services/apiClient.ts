
const CSRF_COOKIE_NAME = "XSRF-TOKEN";
const CSRF_HEADER_NAME = "X-XSRF-TOKEN";

const AUTH_API = "/api/v1/auth";
const REFRESH_ENDPOINT = `${AUTH_API}/refresh-token`;
const AUTH_SESSION_KEY = "yatraflow.authenticated";

let csrfTokenFromResponse: string | null = null;
let authSessionActive = false;
let refreshPromise: Promise<boolean> | null = null;
let sessionExpiryNotified = false;

// --------------------------------------------------
// CSRF TOKEN
// --------------------------------------------------

export function setCsrfToken(token: string | null): void {
    csrfTokenFromResponse = token;
}

// --------------------------------------------------
// AUTH SESSION MARKER
// --------------------------------------------------

export function setAuthSessionActive(active: boolean): void {
    authSessionActive = active;

    if (active) {
        sessionExpiryNotified = false;
    }

    try {
        if (active) {
            localStorage.setItem(AUTH_SESSION_KEY, "true");
        } else {
            localStorage.removeItem(AUTH_SESSION_KEY);
        }
    } catch {
        // Storage may be unavailable.
    }
}

export function hasAuthSessionMarker(): boolean {
    try {
        return localStorage.getItem(AUTH_SESSION_KEY) === "true";
    } catch {
        return authSessionActive;
    }
}

// --------------------------------------------------
// SESSION EXPIRATION
// --------------------------------------------------

function notifySessionExpired(): void {
    if (!authSessionActive && !hasAuthSessionMarker()) {
        return;
    }

    if (sessionExpiryNotified) {
        return;
    }

    sessionExpiryNotified = true;
    authSessionActive = false;

    try {
        localStorage.removeItem(AUTH_SESSION_KEY);
    } catch {
        // Ignore storage errors.
    }

    window.dispatchEvent(
        new CustomEvent("auth:session-expired")
    );
}

// --------------------------------------------------
// COOKIE UTILITIES
// --------------------------------------------------

function getCookie(name: string): string | null {
    if (typeof document === "undefined") {
        return null;
    }

    const cookie = document.cookie
        .split("; ")
        .find((item) => item.startsWith(`${name}=`));

    if (!cookie) {
        return null;
    }

    const value = cookie.substring(name.length + 1);

    try {
        return decodeURIComponent(value);
    } catch {
        return value;
    }
}

// --------------------------------------------------
// API ERROR
// --------------------------------------------------

export class ApiError extends Error {
    readonly status: number;
    readonly responseBody?: unknown;

    constructor(
        message: string,
        status: number,
        responseBody?: unknown
    ) {
        super(message);
        this.name = "ApiError";
        this.status = status;
        this.responseBody = responseBody;
    }
}

function extractErrorMessage(
    data: unknown,
    status: number
): string {
    if (typeof data === "string" && data.trim()) {
        return data;
    }

    if (data && typeof data === "object") {
        const body = data as Record<string, unknown>;

        for (const key of ["message", "detail", "error"]) {
            if (typeof body[key] === "string") {
                return body[key];
            }
        }
    }

    return `Request failed with status ${status}`;
}

// --------------------------------------------------
// RESPONSE PARSING
// --------------------------------------------------

async function parseResponse(
    response: Response
): Promise<unknown> {
    if (response.status === 204) {
        return null;
    }

    const contentType =
        response.headers.get("content-type") ?? "";

    if (contentType.includes("json")) {
        return response.json().catch(() => null);
    }

    return response.text().catch(() => "");
}

// --------------------------------------------------
// CSRF TOKEN INITIALIZATION
// --------------------------------------------------

async function ensureCsrfToken(): Promise<string> {
    const cookieToken = getCookie(CSRF_COOKIE_NAME);

    if (cookieToken) {
        csrfTokenFromResponse = cookieToken;
        return cookieToken;
    }

    if (csrfTokenFromResponse) {
        return csrfTokenFromResponse;
    }

    const response = await fetch(`${AUTH_API}/csrf`, {
        method: "GET",
        credentials: "include",
        headers: {
            Accept: "application/json",
        },
    });

    const data: unknown = await parseResponse(response);

    if (!response.ok) {
        throw new ApiError(
            extractErrorMessage(data, response.status),
            response.status,
            data
        );
    }

    const body = data as Record<string, unknown> | null;

    const token =
        body && typeof body.token === "string"
            ? body.token
            : getCookie(CSRF_COOKIE_NAME);

    if (!token) {
        throw new ApiError(
            "Unable to initialize CSRF protection.",
            response.status,
            data
        );
    }

    csrfTokenFromResponse = token;

    return token;
}

// --------------------------------------------------
// AUTH ENDPOINT CHECK
// --------------------------------------------------

function isAuthEndpoint(endpoint: string): boolean {
    return endpoint.startsWith(AUTH_API);
}

// --------------------------------------------------
// AUTOMATIC ACCESS TOKEN REFRESH
// SINGLE-FLIGHT IMPLEMENTATION
// --------------------------------------------------

export async function refreshAccessToken(): Promise<boolean> {
    if (refreshPromise) {
        return refreshPromise;
    }

    refreshPromise = (async () => {
        try {
            const response = await fetch(REFRESH_ENDPOINT, {
                method: "POST",
                credentials: "include",
                headers: {
                    Accept: "application/json",
                },
            });

            if (!response.ok) {
                notifySessionExpired();
                return false;
            }

            // Browser stores the new HttpOnly access cookie.
            authSessionActive = true;

            return true;
        } catch {
            notifySessionExpired();
            return false;
        } finally {
            refreshPromise = null;
        }
    })();

    return refreshPromise;
}

// --------------------------------------------------
// REQUEST EXECUTION
// --------------------------------------------------

async function executeRequest(
    endpoint: string,
    options: RequestInit,
    retryAfterRefresh = true
): Promise<Response> {
    const method = (options.method ?? "GET").toUpperCase();
    const headers = new Headers(options.headers);

    headers.set("Accept", "application/json");

    const safeMethods = [
        "GET",
        "HEAD",
        "OPTIONS",
        "TRACE",
    ];

    if (!safeMethods.includes(method)) {
        const csrfToken = await ensureCsrfToken();
        headers.set(CSRF_HEADER_NAME, csrfToken);
    }

    const response = await fetch(endpoint, {
        ...options,
        method,
        headers,
        credentials: "include",
    });

    // Do not refresh auth endpoints or guest requests.
    if (
        response.status !== 401 ||
        isAuthEndpoint(endpoint) ||
        !hasAuthSessionMarker()
    ) {
        return response;
    }

    // The retried request also returned 401.
    if (!retryAfterRefresh) {
        notifySessionExpired();
        return response;
    }

    const refreshed = await refreshAccessToken();

    if (!refreshed) {
        return response;
    }

    // Retry the original request exactly once.
    return executeRequest(endpoint, options, false);
}

// --------------------------------------------------
// PUBLIC API REQUEST METHOD
// --------------------------------------------------

export async function apiRequest<T>(
    endpoint: string,
    options: RequestInit = {}
): Promise<T> {
    const response = await executeRequest(endpoint, options);

    const responseData = await parseResponse(response);

    if (!response.ok) {
        throw new ApiError(
            extractErrorMessage(responseData, response.status),
            response.status,
            responseData
        );
    }

    return responseData as T;
}
