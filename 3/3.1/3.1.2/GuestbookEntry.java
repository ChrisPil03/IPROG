/**
 * Modellklass som representerar ett inlägg i gästboken.
 * 
 * @author Chris Pilegård
 */
public class GuestbookEntry {
    private String id;
    private String name;
    private String email;
    private String homepage;
    private String comment;
    private String created;

    /**
     * Skapar ett nytt gästboksinlägg.
     * 
     * @param id inläggets id.
     * @param name namn.
     * @param email e-post.
     * @param homepage hemsida.
     * @param comment kommentar.
     * @param created tidsstämpel.
     */
    public GuestbookEntry(String id, String name, String email, String homepage, String comment, String created){
        this.id = id;
        this.name = name; 
        this.email = email;
        this.homepage = homepage;
        this.comment = comment;
        this.created = created;
    }

    public String getId(){
        return id;
    }

    public String getName(){
        return name;
    }

    public String getEmail(){
        return email;
    }

    public String getHomepage(){
        return homepage;
    }

    public String getComment(){
        return comment;
    }

    public String getCreated(){
        return created;
    }
}