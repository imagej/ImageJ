package ij.gui;
import ij.*;
import ij.plugin.frame.RoiManager;
import java.awt.*;
import java.awt.event.*;
import java.lang.reflect.*;


/**
* This is a non-modal dialog box used to ask the user to perform some task
* while a macro or plugin is running. It implements the waitForUser() macro
* function. It is based on Michael Schmid's Wait_For_User plugin.<br>
* Example:
* <code>new WaitForUserDialog("Use brush to draw on overlay").show();</code>
*/
public class WaitForUserDialog extends Dialog implements ActionListener, KeyListener {
	protected Button button;
	protected Button cancelButton;
	protected MultiLineLabel label;
	static protected int xloc=-1, yloc=-1;
	private boolean escPressed;
	private boolean closed;   // synchronized on 'this'
	
	public WaitForUserDialog(String title, String text) {
		super(IJ.getInstance(), title, false);
		IJ.protectStatusBar(false);
		if (text!=null && text.startsWith("IJ: "))
			text = text.substring(4);
		label = new MultiLineLabel(text, 175);
		if (!IJ.isLinux()) label.setFont(ImageJ.SansSerif14);
		if (IJ.isMacOSX()) {
			RoiManager rm = RoiManager.getInstance();
			if (rm!=null) rm.runCommand("enable interrupts");
		}
        GridBagLayout gridbag = new GridBagLayout(); //set up the layout
        GridBagConstraints c = new GridBagConstraints();
        setLayout(gridbag);
		c.insets = new Insets(6, 6, 0, 6); 
        c.gridx = 0; c.gridy = 0; c.anchor = GridBagConstraints.WEST;
        add(label,c); 
		
		button = new Button("  OK  ");
		button.addActionListener(this);
		button.addKeyListener(this);
        c.insets = new Insets(2, 6, 6, 6); 
        c.gridx = 0; c.gridy = 1; c.anchor = GridBagConstraints.EAST;
        add(button, c);

		if (IJ.isMacro()) {
			cancelButton = new Button(" Cancel ");
			cancelButton.addActionListener(this);
			cancelButton.addKeyListener(this);
			c.anchor = GridBagConstraints.WEST; //same as OK button but WEST	
        	add(cancelButton, c);
        }

		setResizable(false);
		addKeyListener(this);
		GUI.scale(this);
		pack();
		if (xloc==-1)
			GUI.centerOnImageJScreen(this);
		else
			setLocation(xloc, yloc);
		setAlwaysOnTop(true);
	}
	
	public WaitForUserDialog(String text) {
		this("Action Required", text);
	}

	/** Shows the dialog and waits until the user has closed it.
	 *  Must not be called on the Event Dispatch Thread (EDT; the EventQueue thread). */
	public void show() {
		if (EventQueue.isDispatchThread())
			throw new RuntimeException("To avoid a deadlock, WaitForUserDialog must not be called from the Event Queue");
		ij.WindowManager.setProgramWindow(null);  // the user may select another image while we wait
		Enqueuer.runLater(new Runnable() {public void run() {
			synchronized(WaitForUserDialog.this) {
				if (closed) return;              // closed before it was shown
			}
			WaitForUserDialog.super.show();      // not setVisible, which would call this method
		}});
		boolean interrupted = false;
		synchronized(this) {  //wait for OK
			try {
				while (!closed)        // 'closed' also catches a 'close' before we wait
					wait();
			} catch(InterruptedException e) {
				interrupted = true;
			}
		}
		if (interrupted)
			close();                   // e.g. macro aborted: remove the dialog
	}

	/** Closes the dialog; the thread waiting in 'show' continues. May be called from any thread. */
	public void close() {
		synchronized(this) {
			closed = true;
			notify();
		}
		xloc = getLocation().x;
		yloc = getLocation().y;
		Enqueuer.runLater(new Runnable() {public void run() {
			dispose();
		}});
	}

	public void actionPerformed(ActionEvent e) {
		String s = e.getActionCommand();
		if(s.indexOf("Cancel") >= 0){
			escPressed = true;
		}
		close();
	}
	
	public void keyPressed(KeyEvent e) { 
		int keyCode = e.getKeyCode(); 
		IJ.setKeyDown(keyCode); 
		if (keyCode==KeyEvent.VK_ENTER || keyCode==KeyEvent.VK_ESCAPE) {
			escPressed = keyCode==KeyEvent.VK_ESCAPE;
			close();
		}
	}
	
	public boolean escPressed() {
		return escPressed;
	}
	
	public void keyReleased(KeyEvent e) {
		int keyCode = e.getKeyCode(); 
		IJ.setKeyUp(keyCode); 
	}
	
	public void keyTyped(KeyEvent e) {}
	
	/** Returns a reference to the 'OK' button */
	public Button getButton() {
		return button;
	}
	
	/** Display the next WaitForUser dialog at the specified location. */
	public static void setNextLocation(int x, int y) {
		xloc = x;
		yloc = y;
	}


}
