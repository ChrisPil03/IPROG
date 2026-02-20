import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;

/**
 * Data Access Object för gästboken.
 * Ansvarar för kommunikation med databasen.
 * 
 * @author Chris Pilegård
 */
public class GuestbookDAO {
    private Connection connection;

    /**
     * Skapar DAO md given databasanslutning.
     * 
     * @param connection Aktiv JDBC-anslutning.
     */
    public GuestbookDAO(Connection connection){
        this.connection = connection;
    }

    /**
     * Sparar ett nytt inlägg i databasen.
     * 
     * @param entry inlägget som ska sparas.
     * @throws SQLException vid databasfel.
     */
    public void insert(GuestbookEntry entry) throws SQLException{
        String sql = "INSERT INTO guestbook (name, email, homepage, comment) " + "VALUES (?, ?, ?, ?)";
        PreparedStatement ps = connection.prepareStatement(sql);
        ps.setString(1, entry.getName());
        ps.setString(2, entry.getEmail());
        ps.setString(3, entry.getHomepage());
        ps.setString(4, entry.getComment());

        ps.executeUpdate();
        ps.close();
    }

    /**
     * Hämtar alla inlägg från databasen i stigande ordning.
     * 
     * @return lista med gästbokinlägg.
     * @throws SQLException vid databasfel.
     */
    public ArrayList<GuestbookEntry> findAll() throws SQLException{
        ArrayList<GuestbookEntry> list = new ArrayList<>();

        String sql = "SELECT id, name, email, homepage, comment, created " + "FROM guestbook ORDER BY created ASC";
        Statement stmt = connection.createStatement();
        ResultSet rs = stmt.executeQuery(sql);

        while (rs.next()) {
            list.add(new GuestbookEntry(
                rs.getString("id"),
                rs.getString("name"),
                rs.getString("email"),
                rs.getString("homepage"),
                rs.getString("comment"),
                rs.getString("created")
            ));
        }
        rs.close();
        stmt.close();

        return list;
    }

    /**
     * Stänger ner connection om den existerar och inte redan är stängd.
     */
    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}