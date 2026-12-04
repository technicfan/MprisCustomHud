package io.github.technicfan.mpriscustomhud.mpris;

import java.util.ArrayList;
import java.util.List;

import org.freedesktop.dbus.connections.impl.DBusConnection;
import org.freedesktop.dbus.connections.impl.DBusConnectionBuilder;
import org.freedesktop.dbus.exceptions.DBusException;
import org.freedesktop.dbus.interfaces.DBus;
import org.freedesktop.dbus.interfaces.DBusInterface;
import org.freedesktop.dbus.interfaces.DBusSigHandler;
import org.freedesktop.dbus.messages.DBusSignal;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;

public class ConnectionManager {
    private final DBus dbus;
    private final DBusConnection conn;
    private final List<AutoCloseable> sigHandlers = new ArrayList<>();

    private static ConnectionManager instance = null;

    private ConnectionManager() {
        DBusConnection conn = null;
        DBus dbus = null;
        try {
            conn = DBusConnectionBuilder.forSessionBus().build();
            dbus = conn.getRemoteObject("org.freedesktop.DBus", "/", DBus.class);
        } catch (DBusException e) {}
        this.conn = conn;
        this.dbus = dbus;

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            try {
                close();
            } catch (Exception e) {}
        });
    }

    public static ConnectionManager getInstance() {
        if (instance != null) return instance;
        ConnectionManager newInstance = new ConnectionManager();
        if (newInstance.conn != null && newInstance.dbus != null) {
            instance = newInstance;
        }
        return newInstance;
    }

    public boolean isConnected() {
        return dbus != null && conn != null;
    }

    protected String[] names() {
        if (dbus == null) {
            return new String[]{};
        }
        return dbus.ListNames();
    }

    protected String owner(String busName) {
        if (dbus == null) {
            return "";
        }
        return dbus.GetNameOwner(busName);
    }

    protected <T extends DBusInterface> T get(String busName,
            String path, Class<T> clazz) throws DBusException {
        if (conn == null) {
            return null;
        }
        return conn.getRemoteObject(busName, path, clazz);
    }

    protected <T extends DBusSignal> void addSigHandler(Class<T> clazz,
            DBusSigHandler<T> sigHandler) throws DBusException {
        if (conn != null) {
            sigHandlers.add(conn.addSigHandler(clazz, sigHandler));
        }
    }

    protected void close() throws Exception {
        for (AutoCloseable sigHandler : sigHandlers) {
            sigHandler.close();
        }
        conn.close();
    }
}
