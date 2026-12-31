package ij.io;
import java.io.*;
import java.util.*;

/** An ObjectInputStream that only accepts the classes given in the constructor.
 *  Reading a serialized object executes code of the classes in the stream. Data that may come
 *  from an untrusted source (such as an image file) must therefore not be read with a plain
 *  ObjectInputStream, which accepts all classes that ImageJ can access.
 *  An InvalidClassException is thrown, before creating the object, if the stream contains any
 *  other class. Strings and arrays of primitive types are always accepted.
 */
public class RestrictedObjectInputStream extends ObjectInputStream {
	private final Set<String> allowedClasses;

	/** Creates a RestrictedObjectInputStream.
	 *  @param allowedClasses Names of the classes accepted, as returned by Class.getName(). These must
	 *  include the superclasses that are serializable. For dynamic proxy classes, the names of
	 *  all their interfaces are needed. */
	public RestrictedObjectInputStream(InputStream in, String[] allowedClasses) throws IOException {
		super(in);
		this.allowedClasses = new HashSet<String>(Arrays.asList(allowedClasses));
	}

	protected Class<?> resolveClass(ObjectStreamClass desc) throws IOException, ClassNotFoundException {
		String name = desc.getName();
		boolean primitiveArray = name.matches("\\[+[BCDFIJSZ]");
		if (!primitiveArray)
			checkName(name);
		return super.resolveClass(desc);
	}

	protected Class<?> resolveProxyClass(String[] interfaces) throws IOException, ClassNotFoundException {
		for (int i=0; i<interfaces.length; i++)
			checkName(interfaces[i]);
		return super.resolveProxyClass(interfaces);
	}

	private void checkName(String name) throws InvalidClassException {
		if (!allowedClasses.contains(name))
			throw new InvalidClassException(name, "Class not allowed in this data stream");
	}

}
