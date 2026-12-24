package ij.gui;
import ij.*;
import java.awt.event.*;
import java.awt.EventQueue;
import java.awt.GraphicsEnvironment;
import java.awt.Frame;

/** This is an extension of GenericDialog that is non-modal.
 *	@author Johannes Schindelin
 */
public class NonBlockingGenericDialog extends GenericDialog {
	ImagePlus imp;                  //when non-null, this dialog gets closed when the image is closed
	WindowListener windowListener;  //checking for whether the associated window gets closed
	private boolean finished;       //dialog closed (OK, Cancel, disposed); guarded by 'this', see showDialog

	public NonBlockingGenericDialog(String title) {
		super(title, null);
		setModal(false);
		IJ.protectStatusBar(false);
		instance = this;
	}

	/** Shows the dialog and waits until it is closed (OK, Cancel, or closed otherwise).
	 *  Must not be called on the Event Dispatch Thread (EDT; the EventQueue thread).
	 *  Not synchronized while showing the dialog: the event handlers (e.g. actionPerformed,
	 *  on the EDT) must not wait for the lock while this thread waits for the EDT. */
	public void showDialog() {
		synchronized(this) {
			finished = false;
		}
		super.showDialog();
		if (isMacro())
			return;
		if (EventQueue.isDispatchThread())
			throw new RuntimeException("To avoid a deadlock, NonBlockingGenericDialog must not be called from the Event Queue");
 		if (!IJ.macroRunning()) {   // add to Window menu on event dispatch thread
			final NonBlockingGenericDialog thisDialog = this;
			EventQueue.invokeLater(new Runnable() {
				public void run() {
					WindowManager.addWindow(thisDialog);
				}
			});
		}
		if (imp != null) {
			ImageWindow win = imp.getWindow();
			if (win != null) {      //when the associated image closes, also close the dialog
				final NonBlockingGenericDialog gd = this;
				windowListener = new WindowAdapter() {
					public void windowClosed(WindowEvent e) {
						cancelDialogAndClose();
					}
				};
				win.addWindowListener(windowListener);
			}
		}
		synchronized(this) {
			try {
				while (!finished)
					wait();
			} catch (InterruptedException e) { }
		}
	}

	/** Ends waiting in showDialog */
	private synchronized void setFinished() {
		finished = true;
		notifyAll();
	}

	/** Shows the dialog on the EDT (possibly later) if called from another thread */
	public void setVisible(boolean b) {
		if (b && !EventQueue.isDispatchThread())
			Enqueuer.setVisible(this, true);    // calls this method again, on the EDT
		else
			super.setVisible(b);
	}

	/** Gets called if the associated image window is closed */
	private void cancelDialogAndClose() {
		super.windowClosing(null);	// sets wasCanceled=true and does dispose()
	}

	public void actionPerformed(ActionEvent e) {
		super.actionPerformed(e);
		if (!isVisible())
			setFinished();
	}

	public void keyPressed(KeyEvent e) {
		super.keyPressed(e);
		if (wasOKed() || wasCanceled())
			setFinished();
	}

	public void windowClosing(WindowEvent e) {
		super.windowClosing(e);
		if (wasOKed() || wasCanceled())
			setFinished();
	}

	public void dispose() {
		super.dispose();
		setFinished();                  // e.g. when the associated image is closed (cancelDialogAndClose)
		WindowManager.removeWindow(this);
		if (imp != null) {
			ImageWindow win = imp.getWindow();
			if (win != null && windowListener != null)
				win.removeWindowListener(windowListener);
		}
	}

	/** Obsolete, replaced by GUI.newNonBlockingDialog(String,ImagePlus). */
	public static GenericDialog newDialog(String title, ImagePlus imp) {
		return GUI.newNonBlockingDialog(title, imp);
	}

	/** Obsolete, replaced by GUI.newNonBlockingDialog(String). */
	public static GenericDialog newDialog(String title) {
		return GUI.newNonBlockingDialog(title);
	}

	/** Put the dialog into the foreground when the image we work on gets into the foreground */
	@Override
	public void windowActivated(WindowEvent e) {
		if ((e.getWindow() instanceof ImageWindow) && e.getOppositeWindow()!=this)
			toFront();
		WindowManager.setWindow(this);
	}

}
