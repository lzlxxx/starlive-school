package com.dealvault.couponcloud.elysium.project;

import junit.framework.Test;
import junit.framework.TestCase;
import junit.framework.TestSuite;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

/**
 * Unit test for simple App.
 */
public class AppTest 
    extends TestCase
{
    /**
     * Create the test case
     *
     * @param testName name of the test case
     */
    public AppTest( String testName )
    {
        super( testName );
    }

    /**
     * @return the suite of tests being tested
     */
    public static Test suite()
    {
        return new TestSuite( AppTest.class );
    }

    /**
     * Rigourous Test :-)
     */
    public void testApp()
    {
       String pattern = "abba";
       String s = "dog cat cat dog";
        System.out.println(wordPattern(pattern,s));
    }
    public boolean wordPattern(String pattern, String s) {
        char[] pch = pattern.toCharArray();
        Map<Character,String> mapP = new HashMap<>();
        Map<String,Character> mapS = new HashMap<>();
        String[] str = s.split(" ");
        int len = str.length;
        if(pch.length != len){
            return false;
        }
        for(int i = 0;i < len;i ++){
            String flag = str[i];
            Character ttw = pch[i];
            if(mapP.containsKey(pch[i]) && mapP.get(pch[i]) != str[i] ||
                    mapS.containsKey(str[i]) && mapS.get(str[i]) != pch[i]){
                String ss = mapP.get(pch[i]);
                Character rr = mapS.get(str[i]);
                return false;
            }
            mapP.put(pch[i],str[i]);
            mapS.put(str[i],pch[i]);
        }
        return true;

    }
}
