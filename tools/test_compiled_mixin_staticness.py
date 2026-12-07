import unittest
from audit_compiled_mixin_staticness import matching, mismatch, parse, STATIC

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
