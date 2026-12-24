package ij.plugin;
import ij.*;
import ij.gui.*;
import ij.process.*;
import ij.io.*;
import ij.plugin.filter.*;
import ij.util.Tools;
import java.awt.*;
import java.awt.event.*;
import java.util.Vector;

/** This plugin implements the Edit/Options/Wand Tool command. */
public class WandToolOptions implements PlugIn, DialogListener {
	private static final String[] modes = {"Legacy", "4-connected", "8-connected"};
	private static String mode = modes[0];
	private static double tolerance;
	private ImagePlus imp;
	private boolean showCheckbox;
	private static int startx=-1, starty=-1;
	private static int lastImageID;
	private static NonBlockingGenericDialog gd;  // the dialog, if open
	private Checkbox thresholdCheckbox;

 	public void run(String arg) {
 		imp = WindowManager.getCurrentImage();
 		Roi roi = imp!=null?imp.getRoi():null;
 		boolean selection = roi!=null && (roi.getType()==Roi.TRACED_ROI||roi.getType()==Roi.POLYGON);
 		if (imp==null || (lastImageID!=0&&imp.getID()!=lastImageID) || !selection)
 			startx = starty = -1;
 		lastImageID = imp!=null ? imp.getID() : 0;
 		if (gd != null && gd.isDisplayable()) {  // already open (isVisible may be false while being shown)
			WindowManager.toFront(gd);           // current thread is not on the EDT, toFront via the Enqueuer
			return;
		}
 		double sliderMax = 255;
 		int depth = imp!=null?imp.getBitDepth():0;
 		if (depth==16 || depth==32) {
 			sliderMax = imp.getProcessor().getMax() - imp.getProcessor().getMin();
 			if (depth==32) sliderMax+=0.0000000001;
 		}
		double stepSize = 1;
		if (sliderMax > 10000)
			stepSize = Math.round(sliderMax/5000);
		else if (sliderMax < 50 && depth==32)
			stepSize = 0.01*sliderMax;
		if (stepSize != 1)
			stepSize = Tools.parseDouble(IJ.d2s(stepSize, -1));
 		showCheckbox = imp!=null && depth!=24 && WindowManager.getFrame("Threshold")==null && !imp.isThreshold();
		gd = new NonBlockingGenericDialog("Wand Tool");
		gd.addSlider("Tolerance: ", 0, sliderMax, tolerance, stepSize);
		gd.addChoice("Mode:", modes, mode);
		if (showCheckbox) {
			gd.addCheckbox("Enable Thresholding", false);
			thresholdCheckbox = (Checkbox)gd.getCheckboxes().lastElement();
		}
		gd.addCheckbox("Smooth if thresholded", Prefs.smoothWand);
		if (showCheckbox) {
			gd.setInsets(2,0,0);
			gd.addMessage("Thresholded objects are traced and \"Tolerance\"\nis ignored when thresholding is enabled.");
		}
		gd.addDialogListener(this); 
		gd.showDialog();
	}
	
	/** Called on the Event Dispatch Thread (EDT) when the user changes an input field
	 *  (no Enqueuer needed for the dialog), and once in macro mode (then e==null) */
	public boolean dialogItemChanged(GenericDialog gd, AWTEvent e) {
		if (gd.wasCanceled())
			return false;
		tolerance = gd.getNextNumber();
		mode = gd.getNextChoice();
		boolean enableThreshold = showCheckbox && gd.getNextBoolean();
		Prefs.smoothWand = gd.getNextBoolean();
		Object source = e==null ? null : e.getSource();
		ImagePlus currentImp = WindowManager.getCurrentImage(); // the user may have selected another image meanwhile
		if (currentImp!=null)
			imp = currentImp;               // work on the image currently in use
		if (imp==null)
			return true;

		// "Enable Thresholding" checkbox changed (or macro mode)
		if (showCheckbox && (e==null || source==thresholdCheckbox) && imp.getBitDepth()!=24) {
			if (enableThreshold) {
				enableThreshold();          // also traces the thresholded object
				return true;
			} else if (e!=null)
				disableThreshold();         // then the wand traces with the tolerance again (below)
		}

		// Trace again with the new settings
		if (startx<0 || starty<0 || imp.getID()!=lastImageID)
			return true;                    // no wand start point on this image
		boolean toleranceChanged = source!=null &&
				(gd.getSliders().contains(source) || gd.getNumericFields().contains(source));
		if (toleranceChanged && imp.isThreshold())
			return true;                    // the tolerance is ignored for thresholded images
		IJ.doWand(imp, startx, starty, tolerance, mode+(Prefs.smoothWand?" smooth":""));
		return true;
	}

	/** Sets a threshold and opens the "Threshold" dialog. Once the image is thresholded,
	 *  traces the thresholded object at the wand start point. In a separate thread,
	 *  not to block the EDT.
	 *  If there is a wand start point, the threshold is the range that the wand uses with
	 *  the current tolerance (value at the start point +/- tolerance), so the thresholded
	 *  object is the current wand selection. Otherwise (and in legacy mode with tolerance 0)
	 *  the Threshold dialog determines the threshold automatically, without a selection. */
	private void enableThreshold() {
		final ImagePlus imp3 = imp;
		imp3.deleteRoi();
		boolean legacy = mode.startsWith("Legacy") && tolerance==0;
		if (!legacy && startx>=0 && starty>=0 && imp3.getID()==lastImageID) {
			ImageProcessor ip = imp3.getProcessor();
			if (startx<ip.getWidth() && starty<ip.getHeight()) {
				boolean isFloat = ip instanceof FloatProcessor;
				double value = isFloat ? ip.getf(startx, starty) : ip.get(startx, starty); // raw value, as the Wand
				double lower = value - tolerance, upper = value + tolerance;
				if (!isFloat) {                 // integer pixel values within the tolerance
					lower = Math.max(Math.ceil(lower), 0);
					upper = Math.min(Math.floor(upper), ip instanceof ShortProcessor ? 65535 : 255);
				}
				ip.setThreshold(lower, upper, ImageProcessor.RED_LUT);
				imp3.updateAndDraw();
			}
		}
		new Thread(new Runnable() {public void run() {
			IJ.run(imp3, "Threshold...", null);
			for (int i=0; i<40 && !imp3.isThreshold(); i++)
				IJ.wait(50);                    // wait up to 2 sec for the threshold
			if (imp3.isThreshold() && startx>=0 && starty>=0 && imp3.getID()==lastImageID)
				IJ.doWand(imp3, startx, starty, tolerance, mode+(Prefs.smoothWand?" smooth":""));
		}}, "WandThreshold").start();
	}

	/** Closes the "Threshold" dialog and removes the threshold. Called on the EDT. */
	private void disableThreshold() {
		Window win = WindowManager.getWindow("Threshold");
		if (win instanceof ij.plugin.frame.ThresholdAdjuster)
			((ij.plugin.frame.ThresholdAdjuster)win).close();  // otherwise it might set a new threshold
		IJ.resetThreshold(imp);
	}

	public static String getMode() {
		return mode;
	}

	public static double getTolerance() {
		return tolerance;
	}
	
	public static final void setStart(int x, int y) {
		startx = x;
		starty = y;
		ImagePlus imp = WindowManager.getCurrentImage();
		lastImageID = imp!=null ? imp.getID() : 0;
	}

}
