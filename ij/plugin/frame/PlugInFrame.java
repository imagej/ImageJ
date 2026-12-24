package ij.plugin.frame;
import java.awt.*;
import java.awt.event.*;
import ij.*;
import ij.gui.Enqueuer;
import ij.plugin.*;

/**  This is a closeable window that plugins can extend. */
public class PlugInFrame extends Frame implements PlugIn, WindowListener, FocusListener {
	private volatile boolean disposed;  // a show() queued for the EDT is not done any more, see show()


	String title;
	
	public PlugInFrame(String title) {
		super(title);
		enableEvents(AWTEvent.WINDOW_EVENT_MASK);
		this.title = title;
		ImageJ ij = IJ.getInstance();
		addWindowListener(this);
 		addFocusListener(this);
		if (IJ.isLinux()) setBackground(ImageJ.backgroundColor);
		if (ij!=null && !IJ.isMacOSX()) {
			Image img = ij.getIconImage();
			if (img!=null)
				try {setIconImage(img);} catch (Exception e) {}
		}
	}
	
	public void run(String arg) {
	}
	
    public void windowClosing(WindowEvent e) {
    	if (e.getSource()==this) {
    		close();
    		if (IJ.recording())
    			Recorder.record("run", "Close");
    	}
    }
    
	/** Overrides show(), which is also called by setVisible(true). Plugins usually call it
	 *  at the end of their run method, i.e., not on the Event Dispatch Thread (EDT;
	 *  the EventQueue thread). Then the window is shown on the EDT, i.e., possibly later
	 *  (not if it has been disposed in the meanwhile). On the EDT, it is shown immediately. */
	public void show() {
		if (EventQueue.isDispatchThread())
			super.show();
		else {
			disposed = false;           // a disposed window may be shown again (as in AWT)
			Enqueuer.runAndWait(new Runnable() {public void run() {   // wait (max. 2 s) until shown
				if (!disposed)
					show();             // now on the EDT
			}}, Enqueuer.WAIT_TIMEOUT);
		}
	}

	/** Brings this window to the front; when not called on the EDT, this is done on the EDT
	 *  (after showing it, if this is still queued) */
	public void toFront() {
		if (EventQueue.isDispatchThread())
			super.toFront();
		else
			Enqueuer.toFront(this);     // calls this method again, on the EDT
	}

	/** Disposes this window; a show() that is still queued (called before) will not show it */
	public void dispose() {
		disposed = true;
		super.dispose();
	}

    /** Closes this window. */
    public void close() {
		//setVisible(false);
		dispose();
		WindowManager.removeWindow(this);
    }

    public void windowActivated(WindowEvent e) {
		WindowManager.setWindow(this);
	}

	public void focusGained(FocusEvent e) {
		WindowManager.setWindow(this);
	}

    public void windowOpened(WindowEvent e) {}
    public void windowClosed(WindowEvent e) {}
    public void windowIconified(WindowEvent e) {}
    public void windowDeiconified(WindowEvent e) {}
    public void windowDeactivated(WindowEvent e) {}
	public void focusLost(FocusEvent e) {}
}
