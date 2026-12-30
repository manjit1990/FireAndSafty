"""Opt-in diagnostic counters and optional map isolation; normal production behavior remains identical."""
from pathlib import Path
import sys
p=Path(sys.argv[1])/'webApp.js';s=p.read_text()
def swap(a,b):
 global s
 assert s.count(a)==1,(a[:100],s.count(a))
 s=s.replace(a,b,1)
swap('function wp(r){return function(n){r.q5l_1=false;var fsContext=GL.getContext(r.j5l_1);','function wp(r){return function(n){window.fsDiag?.note("renderStart");r.q5l_1=false;var fsContext=GL.getContext(r.j5l_1);')
swap('r.m5l_1.j4z();return f}}function gp(r,n,t)','r.m5l_1.j4z();window.fsDiag?.note("renderEnd");return f}}function gp(r,n,t)')
swap('if(a<=0||u<=0)return;if(this.__fsCanvasSize&&this.__fsCanvasSize[0]===a&&this.__fsCanvasSize[1]===u)return;this.hc6_1.width=a;','if(a<=0||u<=0)return;if(this.__fsCanvasSize&&this.__fsCanvasSize[0]===a&&this.__fsCanvasSize[1]===u)return;window.fsDiag?.note("resize");this.hc6_1.width=a;')
swap('function Mnr(r,viewState){var n=function(target){if(!Number.isInteger(target)||target<0||target>3)return ir;','function Mnr(r,viewState){var n=function(target){if(!Number.isInteger(target)||target<0||target>3)return ir;window.fsDiag?.note("navRequest",target);')
swap('gate.last=performance.now();r.qup(latest)','gate.last=performance.now();window.fsDiag?.note("navCommit",latest);r.qup(latest)')
swap('Z(uar).qup=function(r){this.ftf_1.o23(r)}','Z(uar).qup=function(r){window.fsDiag?.note("selected",r);this.ftf_1.o23(r)}')
swap('Z(jlr).muz=function(){if(!(this.kuz_1==null))return ir;','Z(jlr).muz=function(){if(window.fsDiag?.mapDisabled)return ir;if(!(this.kuz_1==null))return ir;window.fsDiag?.note("mapMount");')
swap('Z(jlr).h1d=function(){var r=this.kuz_1;if(r){','Z(jlr).h1d=function(){var r=this.kuz_1;if(r){window.fsDiag?.note("mapUnmount");')
p.write_text(s)
