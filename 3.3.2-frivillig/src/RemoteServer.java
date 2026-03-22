import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.Vector;

/**
 * Ett interface som utökar Remote för en remote server.
 * 
 * @author Chris Pilegård
 */
public interface RemoteServer extends Remote{
    public void addBall() throws RemoteException;
    public void pauseBalls() throws RemoteException;
    public Vector<Integer> getBalls() throws RemoteException;
}
