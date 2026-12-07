import unittest
from pathlib import Path
import subprocess
import tempfile
import zipfile
from audit_compiled_mixin_staticness import matching, mismatch, parse, STATIC, audit
from mixin_callback_shape import shape, instructions, OPERATION

class CompiledStaticnessTest(unittest.TestCase):
    def test_reproduces_vampire_static_target_bug(self):
        row = ("JawrVampireFoodPenaltyMixin","mixins","VampireEvents","tmm$approvedFoodWithoutPenalty","(ZLFinish;)Z","ModifyExpressionValue",False,"onItemUseFinish")
        target = (STATIC, "onItemUseFinish", "(LFinish;)V")
        self.assertEqual("non-static callback targets static method", mismatch(row,target))
        repaired = row[:6] + (True,) + row[7:]
        self.assertIsNone(mismatch(repaired,target))
        # An instance enclosing method does not have the reported defect;
        # the helper's own staticness is irrelevant.
        self.assertIsNone(mismatch(row,(0,target[1],target[2])))

    def test_exact_descriptor_and_overloads(self):
        methods = [(STATIC,"work","()V",[]),(0,"work","(I)V",[])]
        self.assertEqual([(STATIC,"work","()V")],matching(methods,"work()V"))
        self.assertEqual(2,len(matching(methods,"work")))
        self.assertEqual([],matching(methods,"work(J)V"))

    def test_rejects_invalid_classfile(self):
        with self.assertRaises(ValueError):
            parse(b"not a class")

    def test_actual_invocation_receiver_is_not_enclosing_method_staticness(self):
        target = "Lexample/Target;pay(I)Z"
        anchors = (("INVOKE",target,-1,-1,-1),)
        call = (0xb6,"example/Target","pay","(I)Z")
        native = "(Ljava/lang/Object;)V"
        valid = "(Lexample/Target;I"+OPERATION+")Z"
        self.assertIsNone(shape("WrapOperation",valid,native,[call],anchors))
        missing_receiver = "(I"+OPERATION+")Z"
        self.assertIn("receiver",shape("WrapOperation",missing_receiver,native,[call],anchors))
        static = (0xb8,"example/Target","pay","(I)Z")
        self.assertIsNone(shape("WrapOperation",missing_receiver,native,[static],anchors))
        self.assertIn("receiver",shape("WrapOperation",valid,native,[static],anchors))
        self.assertIn("missing",shape("WrapOperation",valid,native,[],anchors))

    def test_descriptor_shapes(self):
        self.assertIsNone(shape("WrapMethod","(I"+OPERATION+")Z","(I)Z",[],()))
        self.assertIn("mismatch",shape("WrapMethod","(J"+OPERATION+")Z","(I)Z",[],()))
        self.assertIn("mismatch",shape("Inject","(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V","()Z",[],()))
        self.assertIn("mismatch",shape("ModifyVariable","(I)J","()V",[],()))

    def test_decoder_respects_operand_bytes(self):
        self.assertEqual([(0xb8,42)],list(instructions(bytes([0x10,0xb6,0xb8,0,42,0xb1]))))

    def test_fail_closed_on_unimplemented_and_empty_anchors(self):
        self.assertIn("unimplemented",shape("ModifyArgs","()V","()V",[],()))
        self.assertIn("missing",shape("WrapOperation","("+OPERATION+")V","()V",[],()))

    def test_capture_and_coercion(self):
        anchor=(("INVOKE","Lexample/Target;pay()Z",-1,-1,-1),)
        sites=[(0xb8,"example/Target","pay","()Z")]
        good="("+OPERATION+"Ljava/lang/Object;)Z"
        self.assertIsNone(shape("WrapOperation",good,"(Ljava/lang/String;)V",sites,anchor,(1,)))
        bad="("+OPERATION+"Ljava/lang/Integer;)Z"
        self.assertIn("captured",shape("WrapOperation",bad,"(Ljava/lang/String;)V",sites,anchor,(1,)))
        self.assertIn("captured",shape("WrapOperation",good,"()V",sites,anchor,(1,)))
        sugar=((1,"Local",1,-1,-1,""),)
        self.assertIsNone(shape("WrapOperation","("+OPERATION+"Ljava/lang/String;)Z","(Ljava/lang/String;)V",sites,anchor,sugar=sugar))
        self.assertIn("ambiguous",shape("WrapOperation","("+OPERATION+"Ljava/lang/String;)Z","(Ljava/lang/String;Ljava/lang/String;)V",sites,anchor,sugar=sugar))

    def test_argument_slot_and_wide_primitive(self):
        anchor=(("HEAD","",-1,-1,-1),)
        self.assertIsNone(shape("ModifyVariable","(I)I","(JI)V",[],anchor,target_static=True,variable=(1,2,-1)))
        self.assertIn("absent",shape("ModifyVariable","(I)I","(JI)V",[],anchor,target_static=True,variable=(1,1,-1)))

    def test_inject_must_have_native_callsite(self):
        anchor=(("INVOKE","Lexample/Target;pay()Z",-1,-1,-1),)
        cb="(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V"
        self.assertIn("anchor missing",shape("Inject",cb,"()V",[],anchor))
        self.assertIsNone(shape("Inject",cb,"()V",[(0xb8,"example/Target","pay","()Z")],anchor))

    def test_return_value_shape(self):
        anchor=(("RETURN","",-1,-1,-1),)
        self.assertIsNone(shape("ModifyReturnValue","(II)I","(I)I",[],anchor))
        self.assertIn("mismatch",shape("ModifyReturnValue","(II)Z","(I)I",[],anchor))
        self.assertIn("captured",shape("ModifyReturnValue","(IJ)I","(I)I",[],anchor))
        self.assertIn("mismatch",shape("ModifyReturnValue","(I)I","()V",[],anchor))

    def test_compiled_fixture_detects_real_static_mismatch_and_return_handler(self):
        sources={
            "org/spongepowered/asm/mixin/Mixin.java":
                'package org.spongepowered.asm.mixin; @java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.CLASS) public @interface Mixin { String[] targets(); }',
            "org/spongepowered/asm/mixin/injection/At.java":
                'package org.spongepowered.asm.mixin.injection; public @interface At { String value(); }',
            "com/llamalad7/mixinextras/injector/ModifyReturnValue.java":
                'package com.llamalad7.mixinextras.injector; @java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.CLASS) public @interface ModifyReturnValue { String[] method(); org.spongepowered.asm.mixin.injection.At[] at(); }',
            "example/Native.java":
                'package example; public class Native { public static int work(int x) { return x+1; } }',
        }
        with tempfile.TemporaryDirectory() as tmp:
            root=Path(tmp); classes=root/"classes"; classes.mkdir()
            for path,code in sources.items():
                p=root/path; p.parent.mkdir(parents=True,exist_ok=True); p.write_text(code)
            native=root/"native.jar"
            for modifier,should_pass in (("static ",True),("",False)):
                hook=root/"example/Hook.java"
                hook.write_text('package example; @org.spongepowered.asm.mixin.Mixin(targets="example.Native") public class Hook { '
                    '@com.llamalad7.mixinextras.injector.ModifyReturnValue(method={"work(I)I"},at={@org.spongepowered.asm.mixin.injection.At("RETURN")}) '
                    'private '+modifier+'int callback(int value, int original) { return value; } }')
                subprocess.run(["javac","-d",str(classes),*[str(root/p) for p in sources],str(hook)],check=True,capture_output=True)
                with zipfile.ZipFile(native,"w") as z:
                    z.write(classes/"example/Native.class","example/Native.class")
                module=root/"module.jar"
                with zipfile.ZipFile(module,"w") as z:
                    z.write(classes/"example/Hook.class","example/Hook.class")
                    z.writestr("META-INF/neoforge.mods.toml",'[[mixins]]\nconfig="test.mixins.json"\n')
                    z.writestr("test.mixins.json",'{"package":"example","mixins":["Hook"]}')
                if should_pass:
                    self.assertEqual(1,audit(module,[native],require_complete=True)["covered"])
                else:
                    with self.assertRaisesRegex(ValueError,"mismatch=1"):
                        audit(module,[native],require_complete=True)

    def test_compiled_overload_payment_anchor_requires_exact_implementation(self):
        # A name-only selector includes the forwarding overload, even though
        # it contains no payment invocation. The exact body selector must
        # pass without waiving the missing anchor on the forwarder.
        sources={
            "org/spongepowered/asm/mixin/Mixin.java":
                'package org.spongepowered.asm.mixin; @java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.CLASS) public @interface Mixin { String[] targets(); }',
            "org/spongepowered/asm/mixin/injection/At.java":
                'package org.spongepowered.asm.mixin.injection; public @interface At { String value(); String target(); }',
            "com/llamalad7/mixinextras/injector/wrapoperation/WrapOperation.java":
                'package com.llamalad7.mixinextras.injector.wrapoperation; @java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.CLASS) public @interface WrapOperation { String[] method(); org.spongepowered.asm.mixin.injection.At[] at(); int require() default 0; }',
            "com/llamalad7/mixinextras/injector/wrapoperation/Operation.java":
                'package com.llamalad7.mixinextras.injector.wrapoperation; public interface Operation<T> {}',
            "example/Native.java":
                'package example; public class Native { public static int cast(int x) { return cast(x,0); } public static int cast(int x,int extra) { return pay(x); } private static int pay(int x) { return x; } }',
        }
        with tempfile.TemporaryDirectory() as tmp:
            root=Path(tmp); classes=root/"classes"; classes.mkdir()
            for path,code in sources.items():
                p=root/path; p.parent.mkdir(parents=True,exist_ok=True); p.write_text(code)
            for selector,should_pass in (("cast(II)I",True),("cast",False)):
                hook=root/"example/Hook.java"
                hook.write_text('package example; @org.spongepowered.asm.mixin.Mixin(targets="example.Native") public class Hook { '
                    '@com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method="'+selector+'",at=@org.spongepowered.asm.mixin.injection.At(value="INVOKE",target="Lexample/Native;pay(I)I"),require=0) '
                    'private static int callback(int value,com.llamalad7.mixinextras.injector.wrapoperation.Operation<Integer> original) { return value; } }')
                subprocess.run(["javac","-d",str(classes),*[str(root/p) for p in sources],str(hook)],check=True,capture_output=True)
                native=root/"native.jar"; module=root/"module.jar"
                with zipfile.ZipFile(native,"w") as z:
                    z.write(classes/"example/Native.class","example/Native.class")
                with zipfile.ZipFile(module,"w") as z:
                    z.write(classes/"example/Hook.class","example/Hook.class")
                    z.writestr("META-INF/neoforge.mods.toml",'[[mixins]]\nconfig="test.mixins.json"\n')
                    z.writestr("test.mixins.json",'{"package":"example","mixins":["Hook"]}')
                if should_pass:
                    self.assertEqual(1,audit(module,[native],require_complete=True)["covered"])
                else:
                    with self.assertRaisesRegex(ValueError,"mismatch=1"):
                        audit(module,[native],require_complete=True)
