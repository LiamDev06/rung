package dev.liamnet.rung;

import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import javax.sql.DataSource;

public final class SimpleDataSource implements DataSource {

    private static final Pattern POSTGRES_URL_WITH_CREDENTIALS = Pattern.compile("jdbc:postgresql://[^/?]*@.*");

    private final String url;
    private final String user;
    private final String password;

    public SimpleDataSource(final String url, final String user, final String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    public String jdbcUrl() {
        return url;
    }

    @Override
    public Connection getConnection() throws SQLException {
        return connect(user, password);
    }

    @Override
    public Connection getConnection(final String username, final String pass) throws SQLException {
        return connect(username, pass);
    }

    // Drivers put a URL they can't use in their errors and logs, and it can hold a password
    private Connection connect(final String username, final String pass) throws SQLException {
        if (url == null) {
            throw new SQLException("The database URL is missing.");
        }

        if (POSTGRES_URL_WITH_CREDENTIALS.matcher(url).matches()) {
            throw new SQLException("The database URL has a user or password before the host, which PostgreSQL's driver"
                    + " doesn't support. Pass them separately.");
        }

        try {
            return DriverManager.getConnection(url, username, pass);
        } catch (final SQLException exception) {
            throw hideUrl(exception);
        }
    }

    private SQLException hideUrl(final SQLException exception) {
        if (exception.getMessage() == null || !exception.getMessage().contains(url)) {
            return exception;
        }

        final SQLException hidden = new SQLException(
                "No JDBC driver can use the database URL. It should look like jdbc:postgresql://host:5432/db.",
                exception.getSQLState());
        hidden.setStackTrace(exception.getStackTrace());
        return hidden;
    }

    @Override
    public PrintWriter getLogWriter() {
        throw new UnsupportedOperationException();
    }

    @Override
    public void setLogWriter(final PrintWriter out) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void setLoginTimeout(final int seconds) {
        throw new UnsupportedOperationException();
    }

    @Override
    public int getLoginTimeout() {
        return 0;
    }

    @Override
    public Logger getParentLogger() {
        throw new UnsupportedOperationException();
    }

    @Override
    public <T> T unwrap(final Class<T> iface) throws SQLException {
        if (iface.isInstance(this)) {
            return iface.cast(this);
        }
        throw new SQLException(getClass().getName() + " is not a wrapper for " + iface.getName());
    }

    @Override
    public boolean isWrapperFor(final Class<?> iface) {
        return iface.isInstance(this);
    }
}
