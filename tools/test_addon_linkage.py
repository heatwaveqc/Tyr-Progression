import unittest
from addon_linkage import resolve

class AddonLinkageTest(unittest.TestCase):
    def test_inherited_member_and_exact_descriptor(self):
        key=("method","damage","(I)V")
        graph={"Child":(["Base"],set(),set()),"Base":([], {key},set())}
        self.assertTrue(resolve(graph,"Child",key))
        self.assertFalse(resolve(graph,"Child",("method","damage","(F)V")))
    def test_constructors_not_inherited(self):
        key=("method","<init>","()V")
        graph={"Child":(["Base"],set(),set()),"Base":([], {key},set())}
        self.assertFalse(resolve(graph,"Child",key))
    def test_cycle_and_unknown_parent_are_not_evidence(self):
        graph={"A":(["B"],set(),set()),"B":(["A","External"],set(),set())}
        self.assertFalse(resolve(graph,"A",("field","x","I")))
