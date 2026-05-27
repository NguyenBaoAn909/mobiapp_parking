package com.example.app_qlnx;

import android.util.Log;

import java.sql.Connection;
import java.sql.DriverManager;
import java.util.Objects;

public class ConnectionClass {
    protected static String db = "admin_db";
    protected static String ip = "pvl.vn";

    protected static String port = "3306";

    protected static String username = "raspberry";

    protected static String password = "admin6789@";

    public Connection CONN()
    {
        Connection conn = null;
        try{

            Class.forName("com.mysql.jdbc.Driver");
            // String connectionString = "jdbc:mysql://" +ip + ":" +port + "/"+db;
            String connectionString = "jdbc:mysql://pvl.vn:3306/admin_db";
            conn = DriverManager.getConnection(connectionString, username,password);

            //    Class.forName("com.mysql.cj.jdbc.Driver"); // Sửa lại Driver mới
            //    String connectionString = "jdbc:mysql://" + ip + ":" + port + "/" + db + "?useSSL=false";//   conn = DriverManager.getConnection(connectionString, username, password);


        } catch (Exception e) {
            Log.e("ERRO", Objects.requireNonNull(e.getMessage()));
        }
        return conn;

    }

}

