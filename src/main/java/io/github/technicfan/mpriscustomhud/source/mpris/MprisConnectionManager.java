package io.github.technicfan.mpriscustomhud.source.mpris;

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

public class MprisConnectionManager {
    private DBus dbus;
    private DBusConnection conn;
    private final List<AutoCloseable> sigHandlers = new ArrayList<>();

    private static MprisConnectionManager instance = null;

    private MprisConnectionManager() {
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            try {
                close();
            } catch (Exception e) {}
        });
    }

    public static MprisConnectionManager getInstance() {
        if (instance == null) {
            instance = new MprisConnectionManager();
        }
        return instance;
    }

    public void connect() throws DBusException {
        conn = DBusConnectionBuilder.forSessionBus().build();
        dbus = conn.getRemoteObject("org.freedesktop.DBus", "/", DBus.class);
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
        if (conn != null) conn.close();
    }
}
