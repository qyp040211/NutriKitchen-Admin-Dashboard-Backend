package org.example.webback.security;

public final class AdminContext {
    private static final ThreadLocal<AdminSession> SESSION = new ThreadLocal<>();

    private AdminContext() {
    }

    public static void set(AdminSession session) {
        SESSION.set(session);
    }

    public static AdminSession getRequired() {
        AdminSession session = SESSION.get();
        if (session == null) {
            throw new IllegalStateException("admin session missing");
        }
        return session;
    }

    public static Long getAdminId() {
        AdminSession session = SESSION.get();
        return session == null ? null : session.getAdminId();
    }

    public static void clear() {
        SESSION.remove();
    }
}

