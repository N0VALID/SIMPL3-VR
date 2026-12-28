package io.github.n0valid.simpl3vr;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34)
public class UpdatesTest {
    static final String TAG="v0.8.1";
    static final String APK="SIMPL3-VR-"+TAG+".apk";
    static final String URL=Updates.REPO+TAG+"/"+APK;
    static final String RAW=Updates.RAW+TAG+"/dist/"+TAG+".sha256";
    static final String SUM="0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
    static final String LINE=SUM+"  dist/"+APK+"\r\n";
    static final String JSON="{\"tag_name\":\""+TAG+"\",\"assets\":[{\"name\":\""+APK
            +"\",\"browser_download_url\":\""+URL+"\",\"size\":7654,\"digest\":\"sha256:"+SUM+"\"}]}";

    static class Mock implements Updates.Source {
        String api=null,location=Updates.RELEASES+"tag/"+TAG,checksum=LINE;
        ArrayList<String> calls=new ArrayList<>();
        @Override public String read(String url,boolean head,int limit)throws IOException{
            calls.add(url);
            if(Updates.API.equals(url)&&!head){
                if(api==null)throw new IOException("Rate limited");
                return api;
            }
            if((Updates.RELEASES+"latest").equals(url)&&head)return location;
            if(RAW.equals(url)&&!head)return checksum;
            throw new AssertionError("Unexpected request "+url);
        }
    }
    @Test public void validApiUsesOneRequest()throws Exception{
        Mock source=new Mock();
        source.api=JSON;
        Updates u=Updates.latest(source);
        assertEquals(URL,u.url);
        assertEquals(SUM,u.digest);
        assertEquals(7654L,u.size);
        assertEquals(Arrays.asList(Updates.API),source.calls);
    }
    @Test public void absentDigestUsesTagPinnedChecksum()throws Exception{
        Mock source=new Mock();
        source.api=JSON.replace("\"sha256:"+SUM+"\"","null");
        Updates u=Updates.latest(source);
        assertEquals(SUM,u.digest);
        assertEquals(7654L,u.size);
        assertEquals(Arrays.asList(Updates.API,RAW),source.calls);
    }
    @Test public void apiRateLimitUsesCanonicalRedirectAndChecksum()throws Exception{
        Mock source=new Mock();
        Updates u=Updates.latest(source);
        assertEquals(TAG,u.tag);
        assertEquals(URL,u.url);
        assertEquals(-1L,u.size);
        assertEquals(SUM,u.digest);
        assertEquals(Arrays.asList(Updates.API,Updates.RELEASES+"latest",RAW),source.calls);
    }
    @Test public void rejectRedirectAndChecksumSubstitution(){
        Mock source=new Mock();
        String valid=source.location;
        for(String bad:new String[]{null,valid.replace("https","http"),valid+"/other",valid+"?x",valid.replace("N0VALID","other")}){
            source.location=bad;
            assertThrows(IOException.class,()->Updates.latest(source));
        }
        source.location=valid;
        for(String bad:new String[]{SUM,LINE.replace(TAG,"v0.6.9"),LINE+LINE,LINE.replace("dist/","../"),LINE.replace("a","z")}){
            source.checksum=bad;
            assertThrows(IOException.class,()->Updates.latest(source));
        }
    }
    @Test public void olderOrEqualVersionDoesNotRequestAnAsset()throws Exception{
        Mock source=new Mock();
        source.location=Updates.RELEASES+"tag/v"+Updates.VERSION;
        assertNull(Updates.latest(source));
        assertFalse(Updates.newer("v0.5.0"));
        assertFalse(Updates.newer("v0.6.0"));
        assertFalse(Updates.newer("v"+Updates.VERSION));
        assertFalse(Updates.newer("v0.8.1-beta"));
        assertTrue(Updates.newer("v0.10.0"));
    }
    @Test public void rejectInvalidMetadataOrOversize(){
        Mock source=new Mock();
        for(String invalid:new String[]{JSON.replace(URL,URL+"?bad"),JSON.replace(SUM,"bad"),JSON.replace("7654","0"),
                JSON.replace("7654",Long.toString(Updates.MAX_SIZE+1))}){
            source.api=invalid;
            assertThrows(IOException.class,()->Updates.latest(source));
        }
    }
    @Test public void assetRedirectStaysOnGitHubForThisRepository(){
        String asset="https://release-assets.githubusercontent.com/github-production-release-asset/1513323440/7d1dfb1b-9964-431b-9cf2-a74388ec9638?signed=1";
        assertTrue(Updates.assetHost(asset));
        assertFalse(Updates.assetHost(asset.replace("1513323440","1513323441")));
        assertFalse(Updates.assetHost(asset.replace(".com/",".com.example.org/")));
        assertFalse(Updates.assetHost(asset.replace("https:","http:")));
        assertFalse(Updates.assetHost(asset.replace(".com/",".com@other.org/")));
    }
}
