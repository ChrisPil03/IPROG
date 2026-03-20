import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.Vector;

/**
 * Ett interface som utökar Remote för en remote server.
 */
public interface RemoteServer extends Remote{
    public void addBall() throws RemoteException;
    public void pauseBalls() throws RemoteException;
    public Vector<Integer> getBalls() throws RemoteException;

    public void registerClient(String url) throws RemoteException;
    public void unregisterClient(String url) throws RemoteException;
}
