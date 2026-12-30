package fixture.beans;

import java.util.Arrays;
import java.util.Objects;

public class Numbers {

    private int value0;

    private long value1;

    private float value2;

    private double value3;

    private char value4;

    private int[] value5;

    private String[][] value6;

    private Integer value7;

    public int getValue0() {
        return this.value0;
    }

    public void setValue0(int value0) {
        this.value0 = value0;
    }

    public long getValue1() {
        return this.value1;
    }

    public void setValue1(long value1) {
        this.value1 = value1;
    }

    public float getValue2() {
        return this.value2;
    }

    public void setValue2(float value2) {
        this.value2 = value2;
    }

    public double getValue3() {
        return this.value3;
    }

    public void setValue3(double value3) {
        this.value3 = value3;
    }

    public char getValue4() {
        return this.value4;
    }

    public void setValue4(char value4) {
        this.value4 = value4;
    }

    public int[] getValue5() {
        return this.value5;
    }

    public void setValue5(int[] value5) {
        this.value5 = value5;
    }

    public String[][] getValue6() {
        return this.value6;
    }

    public void setValue6(String[][] value6) {
        this.value6 = value6;
    }

    public Integer getValue7() {
        return this.value7;
    }

    public void setValue7(Integer value7) {
        this.value7 = value7;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.value0, this.value1, this.value2, this.value3, this.value4, Arrays.hashCode(this.value5), Arrays.deepHashCode(this.value6), this.value7);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        Numbers other = (Numbers) obj;
        return this.value0 == other.value0
                && this.value1 == other.value1
                && Float.compare(this.value2, other.value2) == 0
                && Double.compare(this.value3, other.value3) == 0
                && this.value4 == other.value4
                && Arrays.equals(this.value5, other.value5)
                && Arrays.deepEquals(this.value6, other.value6)
                && Objects.equals(this.value7, other.value7);
    }

    @Override
    public String toString() {
        return "Numbers [value0=" + this.value0 + ", value1=" + this.value1 + ", value2=" + this.value2 + ", value3=" + this.value3 + ", value4=" + this.value4 + ", value5=" + Arrays.toString(this.value5) + ", value6=" + Arrays.deepToString(this.value6) + ", value7=" + this.value7 + "]";
    }
}
