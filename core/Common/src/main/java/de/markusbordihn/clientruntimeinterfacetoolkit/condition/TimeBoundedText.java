/*
 * Copyright 2026 Markus Bordihn
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and
 * associated documentation files (the "Software"), to deal in the Software without restriction,
 * including without limitation the rights to use, copy, modify, merge, publish, distribute,
 * sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or
 * substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT
 * NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND
 * NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM,
 * DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package de.markusbordihn.clientruntimeinterfacetoolkit.condition;

// java.util.regex.Matcher cannot be interrupted, so the deadline is checked on the charAt reads.
final class TimeBoundedText implements CharSequence {

  private static final int READS_PER_CLOCK_CHECK = 256;

  private final CharSequence text;
  private final long deadlineNanos;
  private int readsUntilClockCheck = READS_PER_CLOCK_CHECK;

  TimeBoundedText(CharSequence text, long deadlineNanos) {
    this.text = text;
    this.deadlineNanos = deadlineNanos;
  }

  @Override
  public char charAt(int index) {
    if (--this.readsUntilClockCheck <= 0) {
      this.readsUntilClockCheck = READS_PER_CLOCK_CHECK;
      if (System.nanoTime() - this.deadlineNanos >= 0) {
        throw new PatternTimeoutException();
      }
    }

    return this.text.charAt(index);
  }

  @Override
  public int length() {
    return this.text.length();
  }

  @Override
  public CharSequence subSequence(int start, int end) {
    return new TimeBoundedText(this.text.subSequence(start, end), this.deadlineNanos);
  }

  @Override
  public String toString() {
    return this.text.toString();
  }
}
