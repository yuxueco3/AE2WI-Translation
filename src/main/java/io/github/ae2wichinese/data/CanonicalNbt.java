package io.github.ae2wichinese.data;

import java.io.DataInput;
import java.io.IOException;
import java.util.Map;
import java.util.TreeMap;

public final class CanonicalNbt {
    private CanonicalNbt() {}

    public static String readRoot(DataInput input) throws IOException {
        int type = input.readUnsignedByte();
        if (type != 10) throw new IOException("Expected compound root");
        input.readUTF();
        return read(input, type, 0);
    }

    private static String read(DataInput input, int type, int depth) throws IOException {
        if (depth > 64) throw new IOException("NBT nesting exceeds 64");
        StringBuilder value = new StringBuilder().append(type).append(':');
        switch (type) {
            case 0: break;
            case 1: value.append(input.readByte()); break;
            case 2: value.append(input.readShort()); break;
            case 3: case 5: value.append(input.readInt()); break;
            case 4: case 6: value.append(input.readLong()); break;
            case 7: {
                int size = length(input);
                value.append(size).append(':');
                for (int i = 0; i < size; i++) value.append(input.readUnsignedByte()).append(',');
                break;
            }
            case 8: append(value, input.readUTF()); break;
            case 9: {
                int elementType = input.readUnsignedByte();
                int size = length(input);
                value.append(elementType).append(':').append(size).append(':');
                for (int i = 0; i < size; i++) append(value, read(input, elementType, depth + 1));
                break;
            }
            case 10: {
                Map<String, String> children = new TreeMap<>();
                int child;
                while ((child = input.readUnsignedByte()) != 0) {
                    String name = input.readUTF();
                    if (children.put(name, read(input, child, depth + 1)) != null)
                        throw new IOException("Duplicate compound key: " + name);
                }
                value.append(children.size()).append(':');
                for (Map.Entry<String, String> entry : children.entrySet()) {
                    append(value, entry.getKey());
                    append(value, entry.getValue());
                }
                break;
            }
            case 11: {
                int size = length(input);
                value.append(size).append(':');
                for (int i = 0; i < size; i++) value.append(input.readInt()).append(',');
                break;
            }
            default: throw new IOException("Unsupported NBT tag type: " + type);
        }
        return value.toString();
    }

    private static int length(DataInput input) throws IOException {
        int size = input.readInt();
        if (size < 0 || size > 1024 * 1024) throw new IOException("Invalid NBT collection size: " + size);
        return size;
    }

    private static void append(StringBuilder builder, String value) {
        builder.append(value.length()).append(':').append(value);
    }
}
