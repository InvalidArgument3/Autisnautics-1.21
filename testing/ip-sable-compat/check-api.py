"""Compare IP's concrete Sable references against old/new jars (including nested jars).
This checks binary signatures, not reflective/mixin selectors or runtime behavior.
"""
import io,struct,zipfile,json,sys,os
class Class:
 def __init__(self,data):
  self.d=data;self.i=8
  n=self.u2();self.cp=[None]*n;j=1
  while j<n:
   tag=self.u1()
   if tag==1:
    length=self.u2();self.cp[j]=self.take(length).decode('utf8',errors='replace')
   elif tag in (7,8,16,19,20):self.cp[j]=(tag,self.u2())
   elif tag in (9,10,11,12,17,18):self.cp[j]=(tag,self.u2(),self.u2())
   elif tag in (3,4):self.take(4)
   elif tag in (5,6):self.take(8);j+=1
   elif tag==15:self.take(3)
   else:raise ValueError(tag)
   j+=1
  self.u2();self.name=self.cls(self.u2());sup=self.u2();self.parents=[self.cls(sup)] if sup else []
  self.parents += [self.cls(self.u2()) for _ in range(self.u2())]
  self.fields=self.members();self.methods=self.members();self.refs=[]
  for c in self.cp:
   if isinstance(c,tuple) and c[0] in (9,10,11):
    nt=self.cp[c[2]];self.refs.append((c[0],self.cls(c[1]),self.cp[nt[1]],self.cp[nt[2]]))
 def take(self,n):v=self.d[self.i:self.i+n];self.i+=n;return v
 def u1(self):return self.take(1)[0]
 def u2(self):return int.from_bytes(self.take(2),'big')
 def cls(self,i):return self.cp[self.cp[i][1]]
 def members(self):
  out=set()
  for _ in range(self.u2()):
   self.u2();name=self.cp[self.u2()];desc=self.cp[self.u2()];out.add((name,desc))
   for _ in range(self.u2()):self.u2();self.take(int.from_bytes(self.take(4),'big'))
  return out

def jars(path):
 out={}
 def load(raw):
  with zipfile.ZipFile(raw) as z:
   for n in z.namelist():
    if n.endswith('.class') and not n.startswith('META-INF/versions/'):
     c=Class(z.read(n));out[c.name]=c
    elif n.endswith('.jar'):load(io.BytesIO(z.read(n)))
 load(path);return out

def resolves(classes,owner,name,desc,field,seen=None):
 seen=set() if seen is None else seen
 if owner in seen or owner not in classes:return False
 seen.add(owner);c=classes[owner]
 return (name,desc) in (c.fields if field else c.methods) or any(resolves(classes,p,name,desc,field,seen) for p in c.parents)

if __name__=='__main__':
 ip,old,new=map(jars,sys.argv[1:4]);refs=set(r for c in ip.values() for r in c.refs if r[1].startswith(os.environ.get('CHECK_PREFIX','dev/ryanhcode/sable/')))
 checked=[];lost=[];baseline_unresolved=[]
 for kind,owner,name,desc in sorted(refs):
  row=[owner,name,desc]
  if resolves(old,owner,name,desc,kind==9):
   checked.append(row)
   if not resolves(new,owner,name,desc,kind==9):lost.append(row)
  else:baseline_unresolved.append(row)
 result={'references':len(refs),'baseline_resolved':len(checked),'missing_in_new':lost,'baseline_unresolved':baseline_unresolved}
 print(json.dumps(result,indent=2));sys.exit(bool(lost))
