import java.rmi.Remote;
import java.rmi.RemoteException;

/**
 * Ett interface som utökar Remote för remote klient.
 */
public interface RemoteClient extends Remote{
    public void showServerClients(String message) throws RemoteException;
}