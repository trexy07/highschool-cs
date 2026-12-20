#! /bin/bash
# author: Max
nloops=1024


cat >Empty.java << EOF
public class Empty
{
	public static void main(String[] args)
	{
		// warmup the jvm a bit
		for (int e = 0; e < 1 << 10; e++)
			;

		long start = System.nanoTime();
		for (int i = 0; i < ${nloops}; i++)
			;
		long end = System.nanoTime();
		long duration = end - start;
		System.out.println(duration);
	}
}
EOF


cat >P1.java << EOF
import drawing.Perlin;
public class P1
{
	public static void main(String[] args)
	{
		// warmup the jvm a bit
		for (int e = 0; e < 1 << 10; e++)
			;
		Perlin p1 = new Perlin();
		long start = System.nanoTime();
		for (int i = 0; i < ${nloops}; i++)
			p1.nextFrame();
		long end = System.nanoTime();
		long duration = end - start;
		System.out.println(duration);
	}
}
EOF


cat >P2.java << EOF
import drawing.Perlinv2;
public class P2
{
	public static void main(String[] args)
	{
		// warmup the jvm a bit
		for (int e = 0; e < 1 << 10; e++)
			;
		Perlinv2 p2 = new Perlinv2();
		long start = System.nanoTime();
		for (int i = 0; i < ${nloops}; i++)
			p2.nextFrame();
		long end = System.nanoTime();
		long duration = end - start;
		System.out.println(duration);
	}
}
EOF


javac Empty.java
javac P1.java
javac P2.java

empty_time=$(java Empty)
p1_time=$(java P1)
p2_time=$(java P2)

echo $empty_time $p1_time $p2_time
