// Regression test: repeated query variables must retain one identity while a
// rule match renames them. Both relations require a=-1 and reject nonnegative a.
import nelumbo.integers

Boolean ::= q0(<Boolean>,<Integer>), q1(<Boolean>,<Integer>,<Boolean>)

Boolean p
Integer y, a

q0(p,y)    <=> p & y=-1
q1(p,y,p)  <=> p & y=-1

q0(a<0,a)     ? [(a=-1)][(a=0),..]
q1(a<0,a,a<0) ? [(a=-1)][(a=0),..]
