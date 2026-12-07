"""JVM descriptor and invocation-shape checks; no provider code is executed."""
import re
import struct

OPERATION = "Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;"
CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo"
TYPES = re.compile(r"\[*(?:L[^;]+;|[BCDFIJSZ])")

def descriptor(desc):
    args, ret = desc[1:].split(")", 1)
    params = TYPES.findall(args)
    if not desc.startswith("(") or "".join(params) != args or not (ret == "V" or TYPES.fullmatch(ret)):
        raise ValueError("bad JVM descriptor " + desc)
    return params, ret

def instructions(code):
    # Fixed-width operand-bearing JVM opcodes, switches, and WIDE.
    lengths = {0x10:1,0x11:2,0x12:1,0x13:2,0x14:2,0x84:2,0xa9:1,
               0xb9:4,0xba:4,0xbb:2,0xbc:1,0xbd:2,0xc0:2,0xc1:2,
               0xc5:3,0xc6:2,0xc7:2,0xc8:4,0xc9:4}
    lengths.update({op:1 for op in (*range(0x15,0x1a),*range(0x36,0x3b))})
    lengths.update({op:2 for op in (*range(0x99,0xa9),*range(0xb2,0xb9))})
    i = 0
    while i < len(code):
        op = code[i]; start = i; i += 1
        if op in (0xaa, 0xab):
            i += (-i) % 4
            if op == 0xaa:
                _, low, high = struct.unpack_from(">iii", code, i)
                if high < low: raise ValueError("bad tableswitch")
                i += 12 + 4*(high-low+1)
            else:
                _, n = struct.unpack_from(">ii", code, i)
                if n < 0: raise ValueError("bad lookupswitch")
                i += 8 + 8*n
        elif op == 0xc4:
            i += 5 if code[i] == 0x84 else 3
        else:
            i += lengths.get(op, 0)
        if i > len(code): raise ValueError("truncated JVM instruction")
        if 0xb2 <= op <= 0xb9:
            yield op, struct.unpack_from(">H", code, start+1)[0]

def compatible(actual, expected, coerced=False):
    # Current compiled @Coerce contract uses Object, not arbitrary reference casts.
    # Wider inheritance/coercion support must resolve actual class hierarchy.
    return actual == expected or (coerced and actual == "Ljava/lang/Object;" and expected.startswith(("L","[")))

def shape(kind, callback, native, sites, anchors, coerced=(), return_coerced=False, *, sugar=(), target_static=False, owner="", variable=(0,-1,-1)):
    args, ret = descriptor(callback); params, result = descriptor(native)
    def match(actual, expected):
        return len(actual) == len(expected) and all(compatible(a,b,i in coerced) for i,(a,b) in enumerate(zip(actual,expected)))
    def return_ok(expected): return compatible(ret, expected, return_coerced)
    sugar_indices = {i for i,*_ in sugar}
    if len(sugar_indices)!=len(sugar) or any(i<0 or i>=len(args) for i in sugar_indices):
        return "invalid/duplicate sugar parameter"
    slots = [] if target_static else [(0,"L"+owner+";")]
    slot = 0 if target_static else 1
    for arg in params:
        slots.append((slot,arg)); slot += 2 if arg in ("J","D") else 1
    def tail(boundary, *, capture=True):
        if any(i<boundary for i in sugar_indices): return "sugar replaces required primary parameter"
        extra = [(i,a) for i,a in enumerate(args) if i>=boundary and i not in sugar_indices]
        if (extra and not capture) or len(extra)>len(params) or any(not compatible(a,b,i in coerced) for (i,a),b in zip(extra,params)):
            return "captured enclosing arguments mismatch"
        for i,kind,args_only,index,ordinal,value in sugar:
            if kind=="Local":
                if args_only:
                    choices = [(s,t) for s,t in slots if t==args[i]]
                    if index>=0: choices = [(s,t) for s,t in choices if s==index]
                    if ordinal>=0: choices = choices[ordinal:ordinal+1]
                    if len(choices)!=1: return "args-only Local capture absent or ambiguous"
                # Non-argument locals require runtime frame/ordinal review.
            elif kind=="Share":
                if not value or not args[i].startswith("Lcom/llamalad7/mixinextras/sugar/ref/"):
                    return "invalid Share parameter"
            else: return "unsupported sugar parameter " + kind
        return None
    if kind == "WrapMethod":
        if OPERATION not in args or not match(args[:args.index(OPERATION)], params) or not return_ok(result):
            return "WrapMethod primary arguments/return mismatch"
        if anchors: return "unexpected WrapMethod anchor"
        return tail(args.index(OPERATION)+1,capture=False)
    elif kind == "Inject":
        expected = CI + (";" if result == "V" else "Returnable;")
        if ret != "V" or expected not in args or (args.index(expected) != 0 and not match(args[:args.index(expected)], params)):
            return "Inject callback info/primary arguments mismatch"
        if not anchors or any(at not in ("HEAD","RETURN","TAIL","INVOKE") for at,*_ in anchors): return "unsupported Inject anchor"
        for at,target,ordinal,opcode,index in anchors:
            if at=="INVOKE":
                if not target.startswith("L") or ";" not in target: return "unsupported Inject target"
                target_owner,member=target[1:].split(";",1); name,desc=member.split("(",1)
                choices=[s for s in sites if s[1:]==(target_owner,name,"("+desc) and (opcode<0 or s[0]==opcode)]
                if not choices or ordinal>=len(choices): return "native Inject anchor missing " + target
        return tail(args.index(expected)+1,capture=False)
    elif kind == "ModifyReturnValue":
        if not anchors or any(at not in ("RETURN","TAIL") for at,*_ in anchors): return "unsupported ModifyReturnValue anchor"
        if result=="V" or not args or not compatible(args[0],result,0 in coerced) or not return_ok(result):
            return "ModifyReturnValue primary value/return mismatch"
        return tail(1)
    elif kind in ("ModifyVariable","ModifyConstant"):
        if not args or not compatible(args[0],ret,0 in coerced): return kind + " primary value/return mismatch"
        if kind=="ModifyVariable":
            if not anchors or any(at not in ("HEAD","STORE") for at,*_ in anchors): return "unsupported ModifyVariable anchor"
            args_only,index,ordinal = variable
            if args_only:
                choices=[(s,t) for s,t in slots if compatible(args[0],t,0 in coerced)]
                if index>=0: choices=[(s,t) for s,t in choices if s==index]
                if ordinal>=0: choices=choices[ordinal:ordinal+1]
                if len(choices)!=1: return "ModifyVariable argument absent or ambiguous"
        return tail(1)
    elif kind in ("WrapOperation","Redirect","ModifyExpressionValue","ModifyArg"):
        if not anchors: return "missing operation anchor"
        for at,target,ordinal,opcode,index in anchors:
            if at == "NEW":
                if kind != "ModifyExpressionValue": return "unsupported NEW injector kind"
                constructor_args,out = descriptor(target)
                if not out.startswith("L"): return "unsupported NEW target " + target
                constructor = "(" + "".join(constructor_args) + ")V"
                matches = [s for s in sites if s == (0xb7,out[1:-1],"<init>",constructor)]
                if not matches or ordinal >= len(matches): return "native operation anchor missing " + target
                if not args or not compatible(args[0],out,0 in coerced) or not return_ok(out):
                    return "NEW expression value mismatch"
                issue=tail(1)
                if issue: return issue
                continue
            if at not in ("INVOKE","FIELD"): return "unsupported operation target kind " + at
            if not target.startswith("L") or ";" not in target: return "unsupported target syntax " + target
            owner,member = target[1:].split(";",1)
            if at == "INVOKE":
                name,desc = member.split("(",1); desc = "(" + desc
            else:
                name,desc = member.split(":",1)
            choices = [s for s in sites if s[1:] == (owner,name,desc) and (opcode<0 or s[0]==opcode)]
            if ordinal >= 0: choices = choices[ordinal:ordinal+1]
            if not choices: return "native operation anchor missing " + target
            for op,_,_,_ in choices:
                if at == "INVOKE":
                    ins,out = descriptor(desc)
                    expected = ([] if op==0xb8 else ["L"+owner+";"]) + ins
                else:
                    expected = (["L"+owner+";"] if op in (0xb4,0xb5) else []) + ([desc] if op in (0xb3,0xb5) else [])
                    out = "V" if op in (0xb3,0xb5) else desc
                if kind == "WrapOperation":
                    if OPERATION not in args or not match(args[:args.index(OPERATION)],expected) or not return_ok(out):
                        return "WrapOperation receiver/arguments/return mismatch " + target
                    issue=tail(args.index(OPERATION)+1)
                    if issue: return issue
                elif kind == "Redirect":
                    if not match(args[:len(expected)],expected) or not return_ok(out):
                        return "Redirect receiver/arguments/return mismatch " + target
                    issue=tail(len(expected))
                    if issue: return issue
                elif kind == "ModifyExpressionValue":
                    if not args or not compatible(args[0],out,0 in coerced) or not return_ok(out):
                        return "ModifyExpressionValue input/return mismatch " + target
                    issue=tail(1)
                    if issue: return issue
                elif kind == "ModifyArg":
                    if at!="INVOKE" or not args or (index>=0 and (index>=len(ins) or not compatible(args[0],ins[index],0 in coerced))) or (index<0 and args[0] not in ins) or not compatible(ret,args[0],return_coerced):
                        return "ModifyArg index/value/return mismatch " + target
                    issue=tail(1)
                    if issue: return issue
    else:
        return "unimplemented injector shape " + kind
    return None
