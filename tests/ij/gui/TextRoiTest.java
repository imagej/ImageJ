package ij.gui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import ij.process.ByteProcessor;
import ij.process.ImageProcessor;
import ij.process.ShortProcessor;

import java.awt.Font;
import java.awt.Rectangle;

import org.junit.Test;

/**
 * Unit tests for {@link TextRoi}.
 *
 * @author Barry DeZonia
 */
public class TextRoiTest {

	TextRoi t;

	private void assertBounds(TextRoi roi, int x, int y) {
		Rectangle bounds = roi.getBounds();
		assertEquals(x,bounds.x);
		assertEquals(y,bounds.y);
		assertTrue(bounds.width>0);
		assertTrue(bounds.height>0);
	}
	
	@Test
	public void testTextRoiIntIntString() {
		
		t = new TextRoi(0,0,"");
		assertBounds(t,0,0);
		assertEquals("", t.getText());

		t = new TextRoi(1,3,"Super-sandwich-man's high, \"round\" shoes!");
		assertBounds(t,1,3);
		assertTrue(t.getBounds().width>1);
		assertTrue(t.getBounds().height>1);
		assertEquals("Super-sandwich-man's high, \"round\" shoes!\n", t.getText());
	}

	@Test
	public void testTextRoiIntIntStringFont() {
		Font font = new Font("SansBatootie",4,3);
		
		t = new TextRoi(0,0,"",font);
		assertBounds(t,0,0);
		assertEquals("", t.getText());

		t = new TextRoi(1,3,"Super-sandwich-man's high, \"round\" shoes!",font);
		assertBounds(t,1,3);
		assertTrue(t.getBounds().width>1);
		assertTrue(t.getBounds().height>1);
		assertEquals("Super-sandwich-man's high, \"round\" shoes!\n", t.getText());
	}

	@Test
	public void testTextRoiIntIntImagePlus() {
		// note - can't test - needs an active imagecanvas
	}

	@Test
	public void testClone() {
		t = new TextRoi(1,3,"Super-sandwich-man's high, \"round\" shoes!");
		TextRoi roi = (TextRoi) t.clone();
		assertEquals(t,roi);
	}

	@Test
	public void testDraw() {
		// note - can't test - needs a graphics context
	}

	/* Removed 7-20-10
	 * because it gives different results when running headless under hudson
	@Test
	public void testDrawPixelsImageProcessor() {
		t = new TextRoi(1,3,"Ab4");
		int size = 30;
		ImageProcessor proc = new ByteProcessor(size,size,new byte[size*size],null);
		proc.setColor(Color.red);
		t.drawPixels(proc);
		int[] expectedNonZeroes = new int[]{194,195,196,216,217,218,224,225,226,245,246,247,248,254,255,256,269,275,276,277,278,279,
											284,285,286,298,299,304,305,306,307,308,309,314,315,316,328,329,334,335,336,337,338,339,
											344,345,346,347,348,349,350,351,357,358,359,364,365,366,367,368,369,370,374,375,376,377,
											378,379,380,381,382,386,387,388,389,393,394,395,398,399,400,404,405,406,407,410,411,412,
											413,416,417,418,423,424,425,428,429,430,434,435,436,441,442,443,445,446,447,453,454,455,
											456,457,458,459,460,461,464,465,466,471,472,473,474,475,476,477,478,479,482,483,484,485,
											486,487,488,489,490,491,494,495,496,501,502,503,504,505,506,507,508,509,512,513,514,515,
											516,517,518,519,520,521,522,524,525,526,531,532,533,534,535,536,537,538,539,541,542,543,
											550,551,552,554,555,556,560,561,562,571,572,573,580,581,582,584,585,586,587,588,589,590,
											591,592,601,602,603,610,611,612,613,614,615,616,617,618,619,620,621,644,645,646,648,649,
											650};
		//RoiHelpers.printNonzeroIndices(proc);
		RoiHelpers.validateNonzeroResult(proc, expectedNonZeroes);
	}
	*/

	@Test
	public void testIsDrawingTool() {
		t = new TextRoi(1,3,"Ab4");
		assertTrue(t.isDrawingTool());  // true of all TextRois
	}

	@Test
	public void testAddChar() {
		
		// Wayne has said this should not be tested. He has updated documentation to tell people not to use it.
		
		/*
		// EMPTY string tests
		
		// backspace
		//validateAddChars("\b","");  //TODO - crash
		// newline
		validateAddChars("\n","");
		// try to add all other nonprinting chars
		for (int i = 0; i < 32; i++)
			if ( ((char)i != '\n') && ((char)i != '\b') )
				validateAddChars(""+(char)i,"");
		
		// ONE CHAR string tests
		
		// backspace
		//validateAddChars("X\b","");  // TODO - return val is "null\n" rather than empty string
		// newline
		validateAddChars("X\n","X\n");  // TODO: this is broken as well: "nullX\n\n" I think
		// try to add all other nonprinting chars
		for (int i = 0; i < 32; i++)
			if ( ((char)i != '\n') && ((char)i != '\b') )
				validateAddChars("X"+(char)i,"X");
		
		// Some general cases
		// TODO
		 */
	}

	@Test
	public void testSetFont1() {
		
		// test setFont(3 params)
		
		// save static values to avoid side effects later
		String savedFontName = TextRoi.getFont();
		int savedSize = TextRoi.getSize();
		int savedStyle = TextRoi.getStyle();
		boolean savedAnti = TextRoi.isAntialiased();

		try {
			TextRoi.setFont("Parp", 93, Font.BOLD);

			assertEquals("Parp",TextRoi.getFont());
			assertEquals(93,TextRoi.getSize());
			assertEquals(Font.BOLD,TextRoi.getStyle());
			assertTrue(TextRoi.isAntialiased());
		} finally {
			TextRoi.setFont(savedFontName,savedSize,savedStyle,savedAnti);
		}
	}

	@Test
	public void testSetFont2() {

		// test setFont(4 params)
		
		// save static values to avoid side effects later
		String savedFontName = TextRoi.getFont();
		int savedSize = TextRoi.getSize();
		int savedStyle = TextRoi.getStyle();
		boolean saveAnti = TextRoi.isAntialiased();
		
		try {
			TextRoi.setFont("Parp", 93, Font.BOLD, !saveAnti);

			assertEquals("Parp",TextRoi.getFont());
			assertEquals(93,TextRoi.getSize());
			assertEquals(Font.BOLD,TextRoi.getStyle());
			assertEquals(!saveAnti, TextRoi.isAntialiased());
		} finally {
			TextRoi.setFont(savedFontName,savedSize,savedStyle,saveAnti);
		}
	}
	
	@Test
	public void testIsAntialiased() {
		// save static values to avoid side effects later
		String savedFontName = TextRoi.getFont();
		int savedSize = TextRoi.getSize();
		int savedStyle = TextRoi.getStyle();
		boolean savedAnti = TextRoi.isAntialiased();

		try {
			TextRoi.setFont("Parp", 93, Font.BOLD, true);
			assertTrue(TextRoi.isAntialiased());

			TextRoi.setFont("Parp", 93, Font.BOLD, false);
			assertFalse(TextRoi.isAntialiased());
		} finally {
			TextRoi.setFont(savedFontName,savedSize,savedStyle,savedAnti);
		}
	}

	@Test
	public void testSetAndGetCurrentFont() {
		Font font1 = new Font("Brietastic",14,5);
		Font font2 = new Font("Cheddarburg",14,5);
		t = new TextRoi(10000,0,"",font1);
		assertEquals(font1,t.getCurrentFont());
		t.setCurrentFont(font2);
		assertEquals(font2,t.getCurrentFont());
	}
    
	@Test
	public void testGetText() {
		t = new TextRoi(10000,0,"");
		assertEquals("",t.getText());

		t = new TextRoi(10000,0,"Oooch");
		assertEquals("Oooch\n",t.getText());

		t = new TextRoi(10000,0,"Weekend\nweather\n\n");
		assertEquals("Weekend\nweather\n\n",t.getText());
	}

	@Test
	public void testSetText() {
		t = new TextRoi(1,3,"old\nstale");
		t.setText("");
		assertEquals("",t.getText());

		t.setText("\n");
		assertEquals("\n",t.getText());

		t.setText("first\n\nlast\n");
		assertEquals("first\n\nlast\n",t.getText());
	}

}
