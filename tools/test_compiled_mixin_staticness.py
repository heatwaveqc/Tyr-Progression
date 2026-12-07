import unittest
from audit_compiled_mixin_staticness import matching, mismatch, parse, STATIC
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
