package com.shashi.utility;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ResourceBundle;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

public class DBUtil {
	private static final int POOL_MAX_SIZE = 10;
	private static final int POOL_MIN_IDLE = 2;
	private static final long POOL_CONNECTION_TIMEOUT_MS = 30000L;
	private static final long POOL_IDLE_TIMEOUT_MS = 600000L;
	private static final long POOL_MAX_LIFETIME_MS = 1800000L;
	/** A negative value lets the pool start without a database connection. */
	private static final long POOL_INITIALIZATION_FAIL_TIMEOUT_MS = -1L;

	private static Connection conn;
	private static HikariDataSource dataSource;

	public DBUtil() {
	}

	/**
	 * Builds the HikariCP pool on first use. The JDBC URL can point to an Amazon RDS
	 * Proxy endpoint (db.connectionString).
	 */
	private static synchronized HikariDataSource providePool() {
		if (dataSource == null || dataSource.isClosed()) {
			ResourceBundle rb = ResourceBundle.getBundle("application");
			String connectionString = rb.getString("db.connectionString");
			String driverName = rb.getString("db.driverName");
			String username = rb.getString("db.username");
			String password = rb.getString("db.password");
			try {
				Class.forName(driverName);
			} catch (ClassNotFoundException e) {
				e.printStackTrace();
			}
			HikariConfig config = new HikariConfig();
			config.setJdbcUrl(connectionString);
			config.setUsername(username);
			config.setPassword(password);
			config.setMaximumPoolSize(POOL_MAX_SIZE);
			config.setMinimumIdle(POOL_MIN_IDLE);
			config.setConnectionTimeout(POOL_CONNECTION_TIMEOUT_MS);
			config.setIdleTimeout(POOL_IDLE_TIMEOUT_MS);
			config.setMaxLifetime(POOL_MAX_LIFETIME_MS);
			config.setInitializationFailTimeout(POOL_INITIALIZATION_FAIL_TIMEOUT_MS);
			dataSource = new HikariDataSource(config);
		}
		return dataSource;
	}

	public static Connection provideConnection() {

		try {
			if (conn == null || conn.isClosed()) {
				conn = providePool().getConnection();

			}
		} catch (SQLException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}

		return conn;
	}

	public static void closeConnection(Connection con) {
		/*
		 * try { if (con != null && !con.isClosed()) {
		 * 
		 * con.close(); } } catch (SQLException e) { // TODO Auto-generated catch block
		 * e.printStackTrace(); }
		 */
	}

	public static void closeConnection(ResultSet rs) {
		try {
			if (rs != null && !rs.isClosed()) {
				try {
					rs.close();
				} catch (SQLException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
			}
		} catch (SQLException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

	public static void closeConnection(PreparedStatement ps) {
		try {
			if (ps != null && !ps.isClosed()) {
				try {
					ps.close();
				} catch (SQLException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
			}
		} catch (SQLException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}
}
