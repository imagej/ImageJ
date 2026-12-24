package ij.gui;
import ij.IJ;
import java.awt.*;

/** Static utility methods for java.awt calls from threads other than the
 *  Event Dispatch Thread (EDT; the EventQueue thread):
 *  With the Enqueuer, the calls are always performed on the EDT, irrespective
 *  of whether the calling thread is the EDT or not. This avoids deadlocks, e.g. with
 *  accessibility software (screen readers etc.).
 *  <p>
 *  Always use these methods instead of directly calling the java.awt method
 *  if the component is already displayable (its window was packed or shown) and
 *  the call may come from a thread other than the EDT. Before a window is packed
 *  or shown, components can be modified from any thread.
 *  Listener callbacks (actionPerformed, keyPressed, mouseMoved, ...) run on the EDT;
 *  there, the java.awt methods may also be called directly.
 *  For modal dialogs, setVisible(true) waits until the dialog is closed (like the java.awt
 *  method); Enqueuer.setVisible shows the dialog on the EDT after all previously enqueued
 *  operations (e.g. pack), so use it if such operations may be pending.
 *  <p>
 *  'Modifying' methods (add, setText, ...) run immediately if called on the EDT,
 *  otherwise they are queued with EventQueue.invokeLater and return at once,
 *  i.e., the change happens later. E.g., <code>myTextField.getText()</code>
 *  called directly after <code>Enqueuer.setText(myTextField, "new text")</code>
 *  may still return the old text, and <code>myWindow.toFront()</code> directly after
 *  <code>Enqueuer.setVisible(myWindow, true)</code> would act on a window that is not
 *  showing yet. So once you use the Enqueuer for a component, also use it for the
 *  following modifications of that component (e.g. Enqueuer.toFront), to keep the order.
 *  To read values after queued modifications, first call waitForEventQueue().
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

	/** Adds Component c2 to Container c, on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread) */
	public static void add(final Container c, final Component c2) {
		runLater(new Runnable() {public void run() {
			c.add(c2);
		}});
	}

	/** Removes Component c2 from Container c, on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread) */
	public static void remove(final Container c, final Component c2) {
		runLater(new Runnable() {public void run() {
			c.remove(c2);
		}});
	}

	/** Removes all components from Container c, on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread) */
	public static void removeAll(final Container c) {
		runLater(new Runnable() {public void run() {
			c.removeAll();
		}});
	}

	/** Validates Container c (lays out its components), on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread) */
	public static void validate(final Container c) {
		runLater(new Runnable() {public void run() {
			c.validate();
		}});
	}

	/** Packs Window w (sets its size to fit its components), on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread) */
	public static void pack(final Window w) {
		runLater(new Runnable() {public void run() {
			w.pack();
		}});
	}

	/** Shows a Window w, on the Event Dispatch Thread (EDT; the EventQueue thread).
	 *  Equivalent to setVisible(w, true), see there. */
	public static void show(final Window w) {
		setVisible(w, true);
	}

	/** Shows or hides Component c (e.g. a Window), on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread).
	 *  For setVisible(true) of a modal Dialog, the calling thread waits until the dialog
	 *  is closed (as with c.setVisible(true)). Since this is done via the EDT, operations
	 *  enqueued previously (e.g. Enqueuer.pack) are done before the dialog is shown.
	 *  NEVER call this method with a modal dialog from synchronized code unless you
	 *  are absolutely sure that the EDT will never need the same lock.
	 *  Otherwise, when called from another thread, waits until the window is shown or hidden,
	 *  but at most WAIT_TIMEOUT (in case the caller holds a lock that the EDT needs; then the
	 *  window will be shown or hidden later). */
	public static void setVisible(final Component c, final boolean b) {
		if (b && c instanceof Dialog && ((Dialog)c).isModal()) {
			runAndWait(new Runnable() {public void run() {
				c.setVisible(true);         // on the EDT, returns when the dialog is closed
			}});
			return;
		}
		runAndWait(new Runnable() {public void run() {
			c.setVisible(b);
		}}, WAIT_TIMEOUT);
	}

	/** Brings Window w to the front (and usually activates it), on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread).
	 *  If w is an iconified Frame, it is de-iconified (restored) first.
	 *  Use this instead of w.toFront() after a queued Enqueuer.setVisible(w, true);
	 *  this ensures the correct sequence of the operations.
	 *  When called by a program (not on the EDT), activation of other windows is ignored
	 *  for a short time (see WindowManager.isUnwantedActivation). */
	public static void toFront(final Window w) {
		ij.WindowManager.setProgramWindow(w);  // only if called by a program, i.e., not on the EDT
		runLater(new Runnable() {public void run() {
			if (w instanceof Frame && ((Frame)w).getState()==Frame.ICONIFIED)
				((Frame)w).setState(Frame.NORMAL);
			w.toFront();
		}});
	}

	/** Sets the state of a Checkbox, on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread). Like Checkbox.setState,
	 *  this does not create an ItemEvent. Does nothing if the Checkbox is null. */
	public static void setState(final Checkbox c, final boolean state) {
		if (c==null) return;
		runLater(new Runnable() {public void run() {
			c.setState(state);
		}});
	}

	/** Sets the state of a CheckboxMenuItem, on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread). Like CheckboxMenuItem.setState,
	 *  this does not create an ItemEvent. Does nothing if the item is null. */
	public static void setState(final CheckboxMenuItem item, final boolean state) {
		if (item==null) return;
		runLater(new Runnable() {public void run() {
			item.setState(state);
		}});
	}

	/** Enables or disables a Component, on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread).
	 *  Does nothing if the component is null. */
	public static void setEnabled(final Component c, final boolean b) {
		if (c==null) return;
		runLater(new Runnable() {public void run() {
			c.setEnabled(b);
		}});
	}

	/** Shows the text of a Component (e.g. a 'Live' button) in bold red if 'boldRed' is true,
	 *  otherwise in plain black (the font name and size remain unchanged).
	 *  Done on the Event Dispatch Thread (EDT; the EventQueue thread).
	 *  Does nothing if the component is null. */
	public static void setBoldRed(final Component c, final boolean boldRed) {
		if (c==null) return;
		runLater(new Runnable() {public void run() {
			Font font = c.getFont();
			if (font!=null)
				c.setFont(font.deriveFont(boldRed ? Font.BOLD : Font.PLAIN));
			c.setForeground(boldRed ? Color.red : Color.black);
		}});
	}

	/** Sets the title of a Frame (e.g. an ImageWindow), on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread) */
	public static void setTitle(final Frame f, final String title) {
		runAndWait(new Runnable() {public void run() {   // wait: e.g. getInfo("window.title") should see it
			f.setTitle(title);
		}}, WAIT_TIMEOUT);
	}

	/** Sets the location of Component c (e.g. a Window on the screen), on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread).
	 *  Use this instead of w.setLocation(x, y) after a queued Enqueuer.setVisible(w, true);
	 *  this ensures the correct sequence of the operations. */
	public static void setLocation(final Component c, final int x, final int y) {
		runLater(new Runnable() {public void run() {
			c.setLocation(x, y);
		}});
	}

	/** Sets the size of Component c, on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread) */
	public static void setSize(final Component c, final int width, final int height) {
		runLater(new Runnable() {public void run() {
			c.setSize(width, height);
		}});
	}

	/** Sets the location and size of Component c, on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread) */
	public static void setBounds(final Component c, final int x, final int y, final int width, final int height) {
		runLater(new Runnable() {public void run() {
			c.setBounds(x, y, width, height);
		}});
	}

	/** Sets the background color of Component c, on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread) */
	public static void setBackground(final Component c, final Color color) {
		runLater(new Runnable() {public void run() {
			c.setBackground(color);
		}});
	}

	/** Returns the background color of Component c, read on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread), i.e., after all previously
	 *  queued changes, such as setBackground. Returns null in case of an error.
	 *  Waits for the EDT if called from another thread; see the class documentation.
	 *  NEVER call this method from synchronized code unless you are absolutely sure
	 *  that the EDT will never need the same lock. */
	public static Color getBackground(final Component c) {
		final Color[] result = new Color[1];
		runAndWait(new Runnable() {public void run() {
			result[0] = c.getBackground();
		}});
		return result[0];
	}

	/** Sets the foreground color (e.g. text color) of Component c, on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread) */
	public static void setForeground(final Component c, final Color color) {
		runLater(new Runnable() {public void run() {
			c.setForeground(color);
		}});
	}

	/** Sets the value of a Scrollbar or other Adjustable (e.g. ImageJ's ScrollbarWithLabel),
	 *  on the Event Dispatch Thread (EDT; the EventQueue thread).
	 *  With accessibility software, setting a Scrollbar may wait for the EDT.
	 *  Reading the value with a.getValue() is safe from any thread, but it may not
	 *  include changes still enqueued by this class. */
	public static void setValue(final Adjustable a, final int value) {
		runLater(new Runnable() {public void run() {
			a.setValue(value);
		}});
	}

	/** Sets the maximum of a Scrollbar or other Adjustable (e.g. ImageJ's ScrollbarWithLabel),
	 *  on the Event Dispatch Thread (EDT; the EventQueue thread) */
	public static void setMaximum(final Adjustable a, final int maximum) {
		runLater(new Runnable() {public void run() {
			a.setMaximum(maximum);
		}});
	}

	/** Sets value, visible amount ('thumb' size), minimum and maximum of a Scrollbar,
	 *  on the Event Dispatch Thread (EDT; the EventQueue thread). See Scrollbar.setValues */
	public static void setValues(final Scrollbar sb, final int value, final int visible, final int minimum, final int maximum) {
		runLater(new Runnable() {public void run() {
			sb.setValues(value, visible, minimum, maximum);
		}});
	}

	/** Sets the text of a TextComponent (TextArea, TextField), on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread) */
	public static void setText(final TextComponent c, final String text) {
		runLater(new Runnable() {public void run() {
			c.setText(text);
		}});
	}

	/** Sets the text of a Label, on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread) */
	public static void setText(final Label c, final String text) {
		runLater(new Runnable() {public void run() {
			c.setText(text);
		}});
	}

	/** Selects the item with the given index of a Choice, on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread) */
	public static void select(final Choice c, final int index) {
		runLater(new Runnable() {public void run() {
			c.select(index);
		}});
	}

	/** Selects the item of a Choice with the given text (if it exists), on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread) */
	public static void select(final Choice c, final String item) {
		runLater(new Runnable() {public void run() {
			c.select(item);
		}});
	}

	/** Appends text to a TextArea, on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread) */
	public static void append(final TextArea c, final String text) {
		runLater(new Runnable() {public void run() {
			c.append(text);
		}});
	}

	/** Inserts text into a TextArea at position pos, on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread) */
	public static void insert(final TextArea c, final String text, final int pos) {
		runLater(new Runnable() {public void run() {
			c.insert(text, pos);
		}});
	}

	/** Replaces the text of a TextArea from position start (inclusive)
	 *  to end (exclusive) with the given text, on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread) */
	public static void replaceRange(final TextArea c, final String text, final int start, final int end) {
		runLater(new Runnable() {public void run() {
			c.replaceRange(text, start, end);
		}});
	}

	/** Selects the text of a TextComponent from position start (inclusive)
	 *  to end (exclusive), on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread) */
	public static void select(final TextComponent c, final int start, final int end) {
		runLater(new Runnable() {public void run() {
			c.select(start, end);
		}});
	}

	/** Sets the caret position of a TextComponent, on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread) */
	public static void setCaretPosition(final TextComponent c, final int pos) {
		runLater(new Runnable() {public void run() {
			c.setCaretPosition(pos);
		}});
	}

	/** Returns the selected text of a TextComponent, read on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread).
	 *  Waits for the EDT if called from another thread; see the class documentation.
	 *  NEVER call this method from synchronized code unless you are absolutely sure
	 *  that the EDT will never need the same lock.
	 *  @return The selected text (empty if none), or null if interrupted or in case of an error */
	public static String getSelectedText(final TextComponent c) {
		final String[] result = new String[1];
		runAndWait(new Runnable() {public void run() {
			result[0] = c.getSelectedText();
		}});
		return result[0];
	}

	/** Returns the text of a TextComponent, read on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread).
	 *  Waits for the EDT if called from another thread; see the class documentation.
	 *  NEVER call this method from synchronized code unless you are absolutely sure
	 *  that the EDT will never need the same lock.
	 *  @return The text, or null if interrupted or in case of an error */
	public static String getText(final TextComponent c) {
		final String[] result = new String[1];
		runAndWait(new Runnable() {public void run() {
			result[0] = c.getText();
		}});
		return result[0];
	}

	/** Returns the caret position of a TextComponent, read on the
	 *  Event Dispatch Thread (EDT; the EventQueue thread), or -1 in case of an error.
	 *  Waits for the EDT if called from another thread; see the class documentation.
	 *  NEVER call this method from synchronized code unless you are absolutely sure
	 *  that the EDT will never need the same lock. */
	public static int getCaretPosition(final TextComponent c) {
		final int[] result = new int[] {-1};
		runAndWait(new Runnable() {public void run() {
			result[0] = c.getCaretPosition();
		}});
		return result[0];
	}

	/** Runs r on the Event Dispatch Thread (EDT; the EventQueue thread), usually later:
	 *  Queues r with EventQueue.invokeLater and returns at once (exceptions in r are
	 *  reported by IJ.handleException). If called on the EDT, runs r immediately (exceptions
	 *  are thrown to the caller); then r is executed before events that are already queued. */
	public static void runLater(final Runnable r) {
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

	/** Runs r on the Event Dispatch Thread (EDT; the EventQueue thread)
	 *  and waits until it has finished (immediately if called on the EDT).
	 *  Exceptions in r are reported by IJ.handleException.
	 *  NEVER call this method from synchronized code unless you are absolutely sure
	 *  that the EDT will never need the same lock (see the class documentation). */
	public static void runAndWait(Runnable r) {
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

	/** Runs r on the Event Dispatch Thread (EDT; the EventQueue thread) and waits until
	 *  it has finished, but not longer than 'timeout' milliseconds (immediately if called
	 *  on the EDT). Returns true if r has finished; false on timeout, then r remains queued
	 *  and will run later. Exceptions in r are reported by IJ.handleException.
	 *  Thus, if the caller holds a lock that the EDT needs, there is no permanent deadlock,
	 *  only a delay; when the caller has released the lock, r runs on the EDT. */
	/** Maximum time (ms) that the 'show' and 'setTitle' operations wait for the EDT. They wait
	 *  because the caller may expect the window to be shown, or the title to be set, when they
	 *  return (as with the java.awt methods); the timeout prevents a deadlock if the caller holds
	 *  a lock that the EDT needs. */
	public static final long WAIT_TIMEOUT = 2000;

	public static boolean runAndWait(final Runnable r, long timeout) {
		if (EventQueue.isDispatchThread()) {
			r.run();
			return true;
		}
		final java.util.concurrent.CountDownLatch done = new java.util.concurrent.CountDownLatch(1);
		EventQueue.invokeLater(new Runnable() {public void run() {
			try {
				r.run();
			} catch (Throwable e) {
				IJ.handleException(e);
			} finally {
				done.countDown();
			}
		}});
		try {
			return done.await(timeout, java.util.concurrent.TimeUnit.MILLISECONDS);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();   // keep the interrupted status
			return false;
		}
	}

	/** Waits until all operations queued for the Event Dispatch Thread (EDT; the EventQueue
	 *  thread) so far are done, e.g. to read values (like the location of a window)
	 *  after queued modifications. Returns immediately if called on the EDT.
	 *  NEVER call this method from synchronized code unless you are absolutely sure
	 *  that the EDT will never need the same lock (see the class documentation). */
	public static void waitForEventQueue() {
		runAndWait(new Runnable() {public void run() {}});
	}
}
