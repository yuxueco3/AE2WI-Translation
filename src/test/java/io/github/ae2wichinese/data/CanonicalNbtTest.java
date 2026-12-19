package io.github.ae2wichinese.data;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import org.junit.Test;
import static org.junit.Assert.*;

public class CanonicalNbtTest {
    private String compound(boolean reverse, int type, int second, boolean reverseList) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream output = new DataOutputStream(bytes);
        output.writeByte(10); output.writeUTF("");
        if (reverse) writeList(output, reverseList);
        output.writeByte(type); output.writeUTF("number");
        if (type == 1) output.writeByte(second); else output.writeInt(second);
        if (!reverse) writeList(output, reverseList);
        output.writeByte(0);
        return CanonicalNbt.readRoot(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));
    }

    private void writeList(DataOutputStream output, boolean reverse) throws IOException {
        output.writeByte(9); output.writeUTF("list"); output.writeByte(3); output.writeInt(2);
        output.writeInt(reverse ? 2 : 1); output.writeInt(reverse ? 1 : 2);
    }

    @Test
    public void sortsCompoundKeysButPreservesNumericTypesAndListOrder() throws Exception {
        assertEquals(compound(false, 3, 5, false), compound(true, 3, 5, false));
        assertNotEquals(compound(false, 3, 5, false), compound(false, 1, 5, false));
        assertNotEquals(compound(false, 3, 5, false), compound(false, 3, 6, false));
        assertNotEquals(compound(false, 3, 5, false), compound(false, 3, 5, true));
    }

    @Test(expected = IOException.class)
    public void rejectsMalformedCollectionLength() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream output = new DataOutputStream(bytes);
        output.writeByte(10); output.writeUTF(""); output.writeByte(7); output.writeUTF("bad"); output.writeInt(-1);
        CanonicalNbt.readRoot(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));
    }
}
