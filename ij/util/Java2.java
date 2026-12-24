package ij.util;
import ij.*;
import ij.Prefs;
import java.awt.*;
import javax.swing.*;
import ij.gui.Enqueuer;

/**
This class contains static methods that use the Java 2 API. They are isolated 
here to prevent errors when ImageJ is running on Java 1.1 JVMs.
*/
public class Java2 {

	public static void setAntialiased(Graphics g, boolean antialiased) {
			Graphics2D g2d = (Graphics2D)g;
			if (antialiased)
				g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			else
				g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
	}

	public static void setAntialiasedText(Graphics g, boolean antialiasedText) {
		Graphics2D g2d = (Graphics2D)g;
		if (antialiasedText) {
			//if (IJ.isMacOSX())
			//	g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
		} else
			g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
	}

	public static int getStringWidth(String s, FontMetrics fontMetrics, Graphics g) {
			java.awt.geom.Rectangle2D r = fontMetrics.getStringBounds(s, g);
			return (int)r.getWidth();
	}

	public static void setBilinearInterpolation(Graphics g, boolean bilinearInterpolation) {
			Graphics2D g2d = (Graphics2D)g;
			if (bilinearInterpolation)
				g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			else
				g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
	}
	
	/** Sets the Swing look and feel to the system look and feel (Windows only). */
	public static void setSystemLookAndFeel() {
		if (!IJ.isWindows())
			return;
		try {
			setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
		} catch(Throwable t) {}
	}

	/** Sets the Swing look and feel. */
	public static void setLookAndFeel(LookAndFeel newLookAndFeel) {
		if (!IJ.isWindows() || newLookAndFeel==null)
			return;
		setLookAndFeel((Object)newLookAndFeel);
	}

	/** Sets the Swing look and feel (a LookAndFeel or its class name). The look and feel
	 *  is global Swing state used for painting; thus it is set on the Event Dispatch Thread
	 *  (EDT; the EventQueue thread). If called from another thread, waits for the EDT. */
	private static void setLookAndFeel(final Object lookAndFeel) {
		if (!EventQueue.isDispatchThread()) {
			Enqueuer.runAndWait(new Runnable() {public void run() {
				setLookAndFeel(lookAndFeel);
			}});
			return;
		}
		try {
			if (lookAndFeel instanceof LookAndFeel)
				UIManager.setLookAndFeel((LookAndFeel)lookAndFeel);
			else
				UIManager.setLookAndFeel((String)lookAndFeel);
		} catch(Throwable t) {}
	}
	
	/** Returns the current Swing look and feel or null. */
	public static LookAndFeel getLookAndFeel() {
		if (!IJ.isWindows())
			return null;
		return UIManager.getLookAndFeel();
	}


}

