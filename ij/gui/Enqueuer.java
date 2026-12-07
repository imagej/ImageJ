package ij.gui;
import ij.IJ;
import java.awt.*;

/** Static utility methods for java.awt calls from threads other than the
 *  event dispatch thread (EDT = EventQueue):
 *  With the Enqueuer, the calls are always performed on the EDT, irrespective
 *  of whether the calling thread is the EDT or not (exception: showing modal dialogs,
 *  see below). This avoids deadlocks, e.g. with accessibility software (screen readers etc.).
 *  <p>
 *  Always use these methods instead of directly calling the java.awt method
 *  if the component is already displayable (its window was packed or shown) and
 *  the call may come from a thread other than the EDT. Before a window is packed
 *  or shown, components can be modified from any thread.
 *  Listener callbacks (actionPerformed, keyPressed, mouseMoved, ...) run on the EDT;
 *  there, the java.awt methods may also be called directly.
 *  For modal dialogs, setVisible(true) is never queued: the calling thread must wait
 *  until the dialog is closed. This works from any thread, so it is also allowed to
 *  directly call the java.awt method setVisible(true) = show() for modal dialogs.
 *  <p>
 *  'Modifying' methods (add, setText, ...) run immediately if called on the EDT,
 *  otherwise they are queued with EventQueue.invokeLater and return at once,
 *  i.e., the change happens later. E.g., <code>myTextField.getText()</code>
 *  called directly after <code>Enqueuer.setText(myTextField, "new text")</code>
 *  may still return the old text, and <code>myWindow.toFront()</code> directly after
 *  <code>Enqueuer.setVisible(myWindow, true)</code> would act on a window that is not
 *  showing yet. So once you use the Enqueuer for a component, also use it for the
 *  following modifications of that component (e.g. Enqueuer.toFront), to keep the order.
 *  Calls on the EDT are not queued, so they may take effect before calls queued
 *  earlier by other threads.
 *  The 'modifying' methods do not wait, so they may also be called while holding a lock
 *  (in synchronized code).
 *  <p>
 *  'Request' methods (getText, ...) wait until the EDT has read the value.
 *  Do not call them from synchronized code (a synchronized method, or a block
 *  <code>synchronized(obj) {...}</code>) if code running on the EDT may need the same
 *  lock, i.e., may call a synchronized method of the same object or synchronize on it.
 *  Code running on the EDT includes paint() and update() of all components and
 *  all listener callbacks (actionPerformed, mouseMoved, windowActivated, ...),
 *  also those of other classes, e.g. of ImageJ windows showing the same image.
 *  Otherwise the EDT may have to wait for the lock while the calling thread waits for
 *  the EDT: a deadlock, which freezes the whole user interface.
 *  If in doubt, read the value before entering the synchronized code, or keep a copy
 *  of the value that is updated by a listener (e.g. a TextListener) on the EDT.
 *  Request methods are also slow if the EDT is busy (e.g. painting a large image).
 */
public class Enqueuer {

	/** Private constructor: avoids creating an instance. All methods are static. */
	private Enqueuer() {}

	/** Adds Component c2 to Container c, on the EDT */
	public static void add(final Container c, final Component c2) {
		run(new Runnable() {public void run() {
			c.add(c2);
		}});
	}

	/** Removes Component c2 from Container c, on the EDT */
	public static void remove(final Container c, final Component c2) {
		run(new Runnable() {public void run() {
			c.remove(c2);
		}});
	}

	/** Removes all components from Container c, on the EDT */
	public static void removeAll(final Container c) {
		run(new Runnable() {public void run() {
			c.removeAll();
		}});
	}

	/** Validates Container c (lays out its components), on the EDT */
	public static void validate(final Container c) {
		run(new Runnable() {public void run() {
			c.validate();
		}});
	}

	/** Packs Window w (sets its size to fit its components), on the EDT */
	public static void pack(final Window w) {
		run(new Runnable() {public void run() {
			w.pack();
		}});
	}

	/** Shows a Window w, on the EDT. Equivalent to setVisible(w, true). */
	public static void show(final Window w) {
		setVisible(w, true);
	}

	/** Shows or hides Component c (e.g. a Window), on the EDT.
	 *  Exception: setVisible(true) of a modal Dialog is done immediately in the
	 *  calling thread, which then waits until the dialog is closed (as with c.setVisible(true)).
	 *  Note that when queued, a window is not showing yet when this method returns,
	 *  e.g. getLocationOnScreen() would fail */
	public static void setVisible(final Component c, final boolean b) {
		if (b && c instanceof Dialog && ((Dialog)c).isModal()) {
			c.setVisible(true);
			return;
		}
		run(new Runnable() {public void run() {
			c.setVisible(b);
		}});
	}

	/** Brings Window w to the front (and usually activates it), on the EDT.
	 *  If w is an iconified Frame, it is de-iconified (restored) first.
	 *  Use this instead of w.toFront() after a queued Enqueuer.setVisible(w, true);
	 *  this ensures the correct sequence of the operations. */
	public static void toFront(final Window w) {
		run(new Runnable() {public void run() {
			if (w instanceof Frame && ((Frame)w).getState()==Frame.ICONIFIED)
				((Frame)w).setState(Frame.NORMAL);
			w.toFront();
		}});
	}

	/** Sets the location of Component c (e.g. a Window on the screen), on the EDT.
	 *  Use this instead of w.setLocation(x, y) after a queued Enqueuer.setVisible(w, true);
	 *  this ensures the correct sequence of the operations. */
	public static void setLocation(final Component c, final int x, final int y) {
		run(new Runnable() {public void run() {
			c.setLocation(x, y);
		}});
	}

	/** Sets the size of Component c, on the EDT */
	public static void setSize(final Component c, final int width, final int height) {
		run(new Runnable() {public void run() {
			c.setSize(width, height);
		}});
	}

	/** Sets the location and size of Component c, on the EDT */
	public static void setBounds(final Component c, final int x, final int y, final int width, final int height) {
		run(new Runnable() {public void run() {
			c.setBounds(x, y, width, height);
		}});
	}

	/** Sets the text of a TextComponent (TextArea, TextField), on the EDT */
	public static void setText(final TextComponent c, final String text) {
		run(new Runnable() {public void run() {
			c.setText(text);
		}});
	}

	/** Appends text to a TextArea, on the EDT */
	public static void append(final TextArea c, final String text) {
		run(new Runnable() {public void run() {
			c.append(text);
		}});
	}

	/** Inserts text into a TextArea at position pos, on the EDT */
	public static void insert(final TextArea c, final String text, final int pos) {
		run(new Runnable() {public void run() {
			c.insert(text, pos);
		}});
	}

	/** Replaces the text of a TextArea from position start (inclusive)
	 *  to end (exclusive) with the given text, on the EDT */
	public static void replaceRange(final TextArea c, final String text, final int start, final int end) {
		run(new Runnable() {public void run() {
			c.replaceRange(text, start, end);
		}});
	}

	/** Selects the text of a TextComponent from position start (inclusive)
	 *  to end (exclusive), on the EDT */
	public static void select(final TextComponent c, final int start, final int end) {
		run(new Runnable() {public void run() {
			c.select(start, end);
		}});
	}

	/** Sets the caret position of a TextComponent, on the EDT */
	public static void setCaretPosition(final TextComponent c, final int pos) {
		run(new Runnable() {public void run() {
			c.setCaretPosition(pos);
		}});
	}

	/** Returns the selected text of a TextComponent, read on the EDT.
	 *  Waits for the EDT if called from another thread; see the class documentation.
	 *  @return The selected text (empty if none), or null if interrupted or in case of an error */
	public static String getSelectedText(final TextComponent c) {
		final String[] result = new String[1];
		runAndWait(new Runnable() {public void run() {
			result[0] = c.getSelectedText();
		}});
		return result[0];
	}

	/** Returns the text of a TextComponent, read on the EDT.
	 *  Waits for the EDT if called from another thread; see the class documentation.
	 *  @return The text, or null if interrupted or in case of an error */
	public static String getText(final TextComponent c) {
		final String[] result = new String[1];
		runAndWait(new Runnable() {public void run() {
			result[0] = c.getText();
		}});
		return result[0];
	}

	/** Returns the caret position of a TextComponent, read on the EDT, or -1 in case of an error.
	 *  Waits for the EDT if called from another thread; see the class documentation. */
	public static int getCaretPosition(final TextComponent c) {
		final int[] result = new int[] {-1};
		runAndWait(new Runnable() {public void run() {
			result[0] = c.getCaretPosition();
		}});
		return result[0];
	}

	/** Runs r immediately if called on the EDT (exceptions are thrown to the caller),
	 *  otherwise queues it with invokeLater (exceptions are reported by IJ.handleException) */
	public static void run(final Runnable r) {
		if (EventQueue.isDispatchThread())
			r.run();
		else
			EventQueue.invokeLater(new Runnable() {public void run() {
				try {
					r.run();
				} catch (Throwable e) {
					IJ.handleException(e);
				}
			}});
	}

	/** Runs r on the EDT and waits until it has finished.
	 *  Exceptions in r are reported by IJ.handleException */
	private static void runAndWait(Runnable r) {
		if (EventQueue.isDispatchThread()) {
			r.run();
			return;
		}
		try {
			EventQueue.invokeAndWait(r);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();   // keep the interrupted status
		} catch (java.lang.reflect.InvocationTargetException e) {
			IJ.handleException(e.getCause());
		}
	}
}
