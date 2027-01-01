package org.novyx.batchsakshi
import org.junit.Assert.*
import org.junit.Test

class EngineTest {
    private fun row(id:String,n:Int=1,complete:Boolean=true)= Notice("jun_central",n,3,"Drug $n","Maker","08/2026","2026-08",id,"","",0f,0f,complete,id,Engine.key(id))
    val b=row("IEW-1487B",26)
    val c=row("IEW-1487C",26)
    val records=listOf(b,c,row("05240198",2,false))+List(5){row("TST2301",101+it)}
    val pilot=Policy(exercise=true)
    fun eval(s:String,p:Policy=pilot,repeat:String=s)=Engine.decide(records,listOf(s),p,repeat)
    @Test fun zeroPreserved(){
        assertEquals("05240198",Engine.key("05240198"))
        assertNotEquals(Engine.key("05240198"),Engine.key("5240198"))
        assertEquals(Why.ZERO,eval("5240198").hits.single().why)
        assertEquals(Verdict.NEAR,eval("5240198").verdict)
    }
    @Test fun shared(){ assertEquals(5,eval("TST2301").hits.size) }
    @Test fun row26(){assertEquals(2,eval("IEW-1487?").hits.size)}
    @Test fun noQuietMerge(){assertEquals(2,Engine.search(listOf(row("AB-0123"),row("AB0123")),listOf("AB0123")).size)}
    @Test fun formatting(){assertEquals(Why.FORMAT,eval("IEW1487B").hits.first().why)}
    @Test fun substitutions(){assertEquals(Why.CONFUSION,eval("1EW-14878").hits.first().why)}
    @Test fun staleBlocksAbsence(){assertEquals(Verdict.UNKNOWN,eval("NA42917",pilot.copy(overdue=true)).verdict)}
    @Test fun archivedBlocksAbsence(){assertEquals(Verdict.UNKNOWN,eval("NA42917",Policy()).verdict)}
    @Test fun updateFailed(){assertEquals(Verdict.UNKNOWN,eval("NA42917",pilot.copy(failed=true)).verdict)}
    @Test fun staleWarning(){assertEquals(Verdict.NEAR,eval(b.code,pilot.copy(overdue=true)).verdict)}
    @Test fun manualRecheckRequired(){assertEquals(Verdict.UNKNOWN,eval("NA42917",repeat="").verdict)}
    @Test fun clearPractice(){assertEquals(Verdict.ABSENT,eval("NA42917").verdict)}
    @Test fun conflictingReadings(){assertEquals(Verdict.UNKNOWN,eval("NA42917",repeat="NA42918").verdict)}
    @Test fun noSuppression(){assertEquals(Verdict.NEAR,eval("NA42917",repeat=b.code).verdict)}
    @Test fun blank(){assertEquals(Verdict.UNKNOWN,eval("").verdict)}
    @Test fun partial(){assertEquals(Verdict.UNKNOWN,eval("NO??23").verdict)}
    @Test fun contextRequired(){assertEquals(Verdict.NEAR,Engine.decide(records,listOf(b.code),pilot,b.code,b.uid,false).verdict)}
    @Test fun confirmed(){assertEquals(Verdict.MATCH,Engine.decide(records,listOf(b.code),pilot,b.code,b.uid,true,"08/26").verdict)}
    @Test fun wrongMonth(){assertEquals(Verdict.NEAR,Engine.decide(records,listOf(b.code),pilot,b.code,b.uid,true,"09/26").verdict)}
    @Test fun investigation(){assertEquals(Verdict.NEAR,Engine.decide(records,listOf("05240198"),pilot,"05240198",records[2].uid,true).verdict)}
    @Test fun parse(){assertEquals("05240198",Engine.parse("Batch No: 05240198\nExp. Jan-27").codes.first())}
    @Test fun printed(){assertEquals(listOf("IEW1480C","IEW-1480B"),Engine.parse("B.no: IEW1480C\nLOT IEW-1480B").codes)}
    @Test fun missingOrExtraGlyph(){
        val r=row("ABZ70051")
        for(s in listOf("ABZ7051","ABZ700051")){
            val d=Engine.decide(listOf(r),listOf(s),pilot,s,r.uid,true)
            assertEquals(Verdict.NEAR,d.verdict)
            assertEquals(Why.ONE_EDIT,d.hits.single().why)
        }
    }
    @Test fun noUnlabelledDateCode(){assertEquals(listOf("IEW-1487B"),Engine.parse("IEW-1487B\n08/2026").codes)}
    @Test fun realPracticeFailure(){
        val n=row("IEW1480C")
        val candidate=Engine.decide(listOf(n),listOf("IEW148C"),pilot,"IEW148C",n.uid,true)
        assertEquals(Verdict.NEAR,candidate.verdict)
        assertEquals(n,candidate.hits.single().notice)
    }
    @Test fun dates(){
        assertEquals("2026-04",Engine.month("04/2026."))
        assertEquals("2027-01",Engine.month("Jan-27"))
        assertEquals("",Engine.month("36 months"))
        assertEquals("",Engine.month(""))
    }
}