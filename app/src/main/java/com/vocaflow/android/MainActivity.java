package com.vocaflow.android;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public final class MainActivity extends Activity {
    private static final int REQUEST_IMPORT_CSV = 1001;
    private static final String TAG_SCROLL_BODY = "scrollBody";
    private WordStore store;
    private LinearLayout root;
    private String currentScreen = "home";
    private WordBook selectedBook;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new WordStore(this);
        showHome();
    }

    @Override
    public void onBackPressed() {
        if ("home".equals(currentScreen)) {
            super.onBackPressed();
        } else {
            showHome();
        }
    }

    private void setScreen(String title, View content, String screen) {
        currentScreen = screen;
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(0xFFF5FAFE);

        TextView header = text(title, 26, Typeface.BOLD, 0xFF12384A);
        header.setPadding(dp(20), dp(18), dp(20), dp(8));
        page.addView(header);

        FrameLayout contentFrame = new FrameLayout(this);
        if (TAG_SCROLL_BODY.equals(content.getTag())) {
            ScrollView scrollView = new ScrollView(this);
            scrollView.addView(content);
            contentFrame.addView(scrollView);
        } else {
            contentFrame.addView(content);
        }
        page.addView(contentFrame, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(dp(6), dp(6), dp(6), dp(8));
        nav.setBackgroundColor(Color.WHITE);
        nav.addView(navButton("홈", () -> showHome()));
        nav.addView(navButton("카드", () -> startCardStudy()));
        nav.addView(navButton("퀴즈", () -> startQuiz()));
        nav.addView(navButton("단어장", () -> showBooks()));
        nav.addView(navButton("설정", () -> showSettings()));
        page.addView(nav);

        root = page;
        setContentView(root);
    }

    private Button navButton(String label, Runnable action) {
        Button button = plainButton(label);
        button.setTextSize(13);
        button.setOnClickListener(v -> action.run());
        button.setLayoutParams(new LinearLayout.LayoutParams(0, dp(48), 1));
        return button;
    }

    private void showHome() {
        selectedBook = store.quickStudyBook();
        LinearLayout body = verticalScroll();
        body.setPadding(dp(20), dp(6), dp(20), dp(20));

        TextView subtitle = text("가볍게 넘기며 반복하는 영어 단어 학습", 17, Typeface.NORMAL, 0xFF40616F);
        body.addView(subtitle);
        body.addView(space(14));

        LinearLayout summary = card();
        summary.addView(text(selectedBook.name, 22, Typeface.BOLD, 0xFF12384A));
        StudySlice next = store.nextQuickStudySession();
        summary.addView(text("다음 세션 " + (next.index + 1) + " · " + next.words.size() + "개 단어", 15, Typeface.NORMAL, 0xFF527080));
        summary.addView(text("연속 학습 " + store.streakCount() + "일", 15, Typeface.NORMAL, 0xFF527080));
        if (store.shouldShowDday()) {
            summary.addView(text(store.targetNameDescription() + " · " + store.dDayText(), 18, Typeface.BOLD, 0xFFB0442E));
        }
        body.addView(summary);
        body.addView(space(14));

        body.addView(primaryButton("카드 학습 시작", () -> startCardStudy()));
        body.addView(primaryButton("타이핑 퀴즈 시작", () -> startQuiz()));
        body.addView(outlineButton("빠른 학습 단어장 선택", () -> chooseQuickBook()));
        body.addView(outlineButton("단어장 관리", () -> showBooks()));

        setScreen("VocaFlow", body, "home");
    }

    private void chooseQuickBook() {
        List<WordBook> books = store.books();
        String[] names = new String[books.size()];
        for (int i = 0; i < books.size(); i++) names[i] = books.get(i).name;
        new AlertDialog.Builder(this)
                .setTitle("빠른 학습 단어장")
                .setItems(names, (dialog, which) -> {
                    store.setQuickStudyBook(books.get(which).id);
                    showHome();
                })
                .show();
    }

    private void startCardStudy() {
        StudySlice slice = store.nextQuickStudySession();
        showCardStudy(new StudySession(slice.words, slice.book.id, slice.index));
    }

    private void showCardStudy(StudySession session) {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(20), dp(4), dp(20), dp(20));

        ProgressBar progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(Math.max(1, session.totalCount));
        body.addView(progress, new LinearLayout.LayoutParams(-1, dp(10)));

        TextView status = text("", 15, Typeface.NORMAL, 0xFF527080);
        body.addView(status);

        CheckBox preview = new CheckBox(this);
        preview.setText("앞면에 예문 미리 보기");
        body.addView(preview);

        LinearLayout card = card();
        card.setGravity(Gravity.CENTER);
        card.setMinimumHeight(dp(310));
        TextView term = text("", 34, Typeface.BOLD, 0xFF12384A);
        term.setGravity(Gravity.CENTER);
        TextView detail = text("", 18, Typeface.NORMAL, 0xFF1F2F36);
        detail.setGravity(Gravity.CENTER);
        card.addView(term);
        card.addView(detail);
        body.addView(card, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.CENTER);
        actions.addView(outlineButton("다시 보기", session::markCurrentForReview));
        actions.addView(outlineButton("되돌리기", () -> {
            if (!session.undoLastAction()) Toast.makeText(this, "되돌릴 카드가 없습니다.", Toast.LENGTH_SHORT).show();
        }));
        actions.addView(primaryButton("외움", session::markCurrentAsMemorized));
        body.addView(actions);

        final boolean[] answer = {false};
        final Runnable[] refresh = new Runnable[1];
        refresh[0] = () -> {
            Word word = session.currentWord();
            if (word == null) {
                session.markCompleted(store);
                showResult("학습 결과", session.totalCount, session.memorizedCount, session.reviewCount, "외운 비율", "외움", "다시 보기");
                return;
            }
            progress.setProgress(session.memorizedCount);
            status.setText("진행 " + session.memorizedCount + " / " + session.totalCount + " · 다시 보기 " + session.reviewCount + " · 남은 카드 " + session.queue.size());
            term.setText(word.term);
            if (answer[0]) {
                detail.setText(word.meaning + "\n[" + word.reading + "]\n\n" + word.example + "\n" + word.exampleMeaning);
            } else if (preview.isChecked() && !word.example.isEmpty()) {
                detail.setText(word.example + "\n\n카드를 눌러 뜻을 확인하세요.");
            } else {
                detail.setText("카드를 눌러 뜻을 확인하세요.");
            }
        };
        Runnable wrappedRefresh = () -> {
            answer[0] = false;
            refresh[0].run();
        };
        card.setOnClickListener(v -> {
            answer[0] = !answer[0];
            refresh[0].run();
        });
        preview.setOnCheckedChangeListener((buttonView, isChecked) -> refresh[0].run());
        for (int i = 0; i < actions.getChildCount(); i++) {
            View view = actions.getChildAt(i);
            view.setOnClickListener(v -> {
                CharSequence label = ((Button) v).getText();
                if ("외움".contentEquals(label)) session.markCurrentAsMemorized();
                else if ("다시 보기".contentEquals(label)) session.markCurrentForReview();
                else if (!session.undoLastAction()) Toast.makeText(this, "되돌릴 카드가 없습니다.", Toast.LENGTH_SHORT).show();
                wrappedRefresh.run();
            });
        }
        addSwipe(card, session, wrappedRefresh);
        refresh[0].run();
        setScreen("카드 학습", body, "study");
    }

    private void addSwipe(View card, StudySession session, Runnable refresh) {
        final float[] downY = new float[1];
        card.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                downY[0] = event.getY();
                return true;
            }
            if (event.getAction() == MotionEvent.ACTION_UP) {
                float delta = event.getY() - downY[0];
                if (delta < -90) {
                    session.markCurrentAsMemorized();
                    refresh.run();
                    return true;
                }
                if (delta > 90) {
                    session.markCurrentForReview();
                    refresh.run();
                    return true;
                }
                v.performClick();
                return true;
            }
            return true;
        });
    }

    private void startQuiz() {
        StudySlice slice = store.nextQuickStudySession();
        showQuiz(new ArrayList<>(slice.words), slice.book.id, slice.index);
    }

    private void showQuiz(List<Word> words, String bookId, int index) {
        Collections.shuffle(words);
        LinearLayout body = verticalScroll();
        body.setPadding(dp(20), dp(4), dp(20), dp(20));
        int total = words.size();
        final int[] correct = {0};
        Set<String> reviewed = new HashSet<>();

        ProgressBar progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(Math.max(1, total));
        body.addView(progress, new LinearLayout.LayoutParams(-1, dp(10)));
        TextView status = text("", 15, Typeface.NORMAL, 0xFF527080);
        TextView question = text("", 28, Typeface.BOLD, 0xFF12384A);
        question.setGravity(Gravity.CENTER);
        EditText answer = new EditText(this);
        answer.setHint("뜻 입력");
        answer.setSingleLine(false);
        answer.setInputType(InputType.TYPE_CLASS_TEXT);
        TextView feedback = text("", 16, Typeface.NORMAL, 0xFF1F2F36);
        body.addView(status);
        body.addView(cardWith(question));
        body.addView(answer);
        body.addView(primaryButton("정답 확인", () -> {}));
        Button check = (Button) body.getChildAt(body.getChildCount() - 1);
        body.addView(outlineButton("모르겠음", () -> {}));
        Button dontKnow = (Button) body.getChildAt(body.getChildCount() - 1);
        body.addView(feedback);

        final boolean[] waitingNext = {false};
        final Runnable[] refresh = new Runnable[1];
        refresh[0] = () -> {
            if (words.isEmpty()) {
                store.markSessionCompleted(bookId, index);
                showResult("타이핑 퀴즈 결과", total, correct[0], reviewed.size(), "정답률", "맞음", "복습");
                return;
            }
            Word word = words.get(0);
            progress.setProgress(correct[0]);
            status.setText("진행 " + correct[0] + " / " + total + " · 남은 문제 " + words.size());
            question.setText(word.term + (word.example.isEmpty() ? "" : "\n\n예문: " + word.example));
            answer.setText("");
            answer.setEnabled(true);
            feedback.setText("");
            check.setText("정답 확인");
            dontKnow.setVisibility(View.VISIBLE);
            waitingNext[0] = false;
        };
        check.setOnClickListener(v -> {
            if (waitingNext[0]) {
                refresh[0].run();
                return;
            }
            Word word = words.get(0);
            String input = answer.getText().toString().trim();
            if (input.isEmpty()) {
                answer.requestFocus();
                return;
            }
            words.remove(0);
            if (word.meaning.contains(input)) {
                correct[0]++;
                store.mark(word, StudyState.MEMORIZED);
                feedback.setText("정답\n" + answerText(word));
            } else {
                reviewed.add(word.term);
                store.mark(word, StudyState.REVIEW);
                insertReviewWord(words, word);
                feedback.setText("오답\n정답: " + answerText(word));
            }
            answer.setEnabled(false);
            waitingNext[0] = true;
            check.setText("다음 문제");
            dontKnow.setVisibility(View.GONE);
            progress.setProgress(correct[0]);
        });
        dontKnow.setOnClickListener(v -> {
            Word word = words.remove(0);
            reviewed.add(word.term);
            store.mark(word, StudyState.REVIEW);
            insertReviewWord(words, word);
            feedback.setText("모르겠음\n정답: " + answerText(word));
            answer.setEnabled(false);
            waitingNext[0] = true;
            check.setText("다음 문제");
            dontKnow.setVisibility(View.GONE);
        });
        refresh[0].run();
        setScreen("타이핑 퀴즈", body, "quiz");
    }

    private void insertReviewWord(List<Word> words, Word word) {
        ReviewQueue.insertForLaterReview(words, word, new Random());
    }

    private String answerText(Word word) {
        return word.meaning + "\n발음: [" + word.reading + "]"
                + (word.example.isEmpty() ? "" : "\n예문: " + word.example)
                + (word.exampleMeaning.isEmpty() ? "" : "\n해석: " + word.exampleMeaning);
    }

    private void showResult(String title, int total, int memorized, int review, String percentLabel, String memorizedLabel, String reviewLabel) {
        LinearLayout body = verticalScroll();
        body.setPadding(dp(20), dp(8), dp(20), dp(20));
        int percent = total == 0 ? 0 : (int) ((memorized / (double) total) * 100);
        LinearLayout result = card();
        result.addView(text("오늘 학습 완료", 24, Typeface.BOLD, 0xFF12384A));
        result.addView(text("전체 " + total, 18, Typeface.NORMAL, 0xFF1F2F36));
        result.addView(text(percentLabel + " " + percent + "%", 18, Typeface.BOLD, 0xFF165C7D));
        result.addView(text(memorizedLabel + " " + memorized, 18, Typeface.NORMAL, 0xFF2F7D4A));
        result.addView(text(reviewLabel + " " + review, 18, Typeface.NORMAL, 0xFFB0442E));
        body.addView(result);
        body.addView(primaryButton("홈으로", () -> showHome()));
        setScreen(title, body, "result");
    }

    private void showBooks() {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(20), dp(4), dp(20), dp(20));
        List<WordBook> books = store.books();
        List<String> labels = new ArrayList<>();
        for (WordBook book : books) {
            labels.add(book.name + "\n" + book.words.size() + "개 단어 · 세션 " + store.completedSessionCount(book.id) + "/" + store.sessionCount(book));
        }
        ListView list = new ListView(this);
        list.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels));
        list.setOnItemClickListener((parent, view, position, id) -> {
            selectedBook = books.get(position);
            showWordList(selectedBook);
        });
        body.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        body.addView(primaryButton("CSV 단어장 가져오기", this::importCsv));
        setScreen("단어장", body, "books");
    }

    private void showWordList(WordBook book) {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(20), dp(4), dp(20), dp(20));
        TextView summary = text(book.name + " · " + book.words.size() + "개", 17, Typeface.BOLD, 0xFF12384A);
        body.addView(summary);
        List<String> rows = new ArrayList<>();
        for (Word word : book.words) rows.add(word.term + " · " + word.meaning + "\n" + word.state.label);
        ListView list = new ListView(this);
        list.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, rows));
        body.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        body.addView(outlineButton("빠른 학습으로 지정", () -> {
            store.setQuickStudyBook(book.id);
            Toast.makeText(this, "빠른 학습 단어장으로 지정했습니다.", Toast.LENGTH_SHORT).show();
            showBooks();
        }));
        if (!"default".equals(book.id)) {
            body.addView(outlineButton("이름 변경", () -> renameBook(book)));
            body.addView(outlineButton("삭제", () -> {
                store.deleteBook(book.id);
                showBooks();
            }));
        }
        setScreen("단어 목록", body, "words");
    }

    private void renameBook(WordBook book) {
        EditText input = new EditText(this);
        input.setText(book.name);
        new AlertDialog.Builder(this)
                .setTitle("단어장 이름")
                .setView(input)
                .setPositiveButton("저장", (dialog, which) -> {
                    store.renameBook(book.id, input.getText().toString());
                    showBooks();
                })
                .setNegativeButton("취소", null)
                .show();
    }

    private void importCsv() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        startActivityForResult(intent, REQUEST_IMPORT_CSV);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_IMPORT_CSV && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            try {
                String content = readText(uri);
                List<Word> words = CsvWordParser.words(content);
                if (words.isEmpty()) {
                    Toast.makeText(this, "CSV에서 단어를 찾지 못했습니다.", Toast.LENGTH_LONG).show();
                    return;
                }
                store.addCustomBook("가져온 단어장", words);
                showBooks();
            } catch (IOException e) {
                Toast.makeText(this, "CSV 파일을 읽을 수 없습니다.", Toast.LENGTH_LONG).show();
            }
        }
    }

    private String readText(Uri uri) throws IOException {
        StringBuilder builder = new StringBuilder();
        try (InputStream input = getContentResolver().openInputStream(uri);
             BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) builder.append(line).append('\n');
        }
        return builder.toString();
    }

    private void showSettings() {
        LinearLayout body = verticalScroll();
        body.setPadding(dp(20), dp(4), dp(20), dp(20));

        TextView count = text("", 18, Typeface.BOLD, 0xFF12384A);
        body.addView(cardWith(count));
        LinearLayout countActions = new LinearLayout(this);
        countActions.addView(outlineButton("-5", () -> {
            store.setSessionWordCount(store.sessionWordCount() - 5);
            showSettings();
        }));
        countActions.addView(primaryButton("+5", () -> {
            store.setSessionWordCount(store.sessionWordCount() + 5);
            showSettings();
        }));
        body.addView(countActions);

        CheckBox dday = new CheckBox(this);
        dday.setText("D-day 표시");
        dday.setChecked(store.isDdayEnabled());
        dday.setOnCheckedChangeListener((buttonView, isChecked) -> store.setDdayEnabled(isChecked));
        body.addView(dday);
        body.addView(outlineButton("D-day 이름 설정", this::setTargetName));
        body.addView(outlineButton("D-day 날짜 설정", this::setTargetDate));
        body.addView(outlineButton("CSV 작성 형식 보기", this::showCsvHelp));
        body.addView(outlineButton("학습 기록 초기화", () -> {
            store.resetStudyStates();
            showSettings();
        }));

        TextView info = text("VocaFlow\n카드 스와이프와 타이핑 퀴즈로 단어를 반복 학습하는 Android 앱입니다.", 15, Typeface.NORMAL, 0xFF527080);
        body.addView(cardWith(info));
        count.setText("세션 단어 수 " + store.sessionWordCount() + "개\n총 단어장 " + store.books().size() + "개 · 총 단어 " + store.allWords().size() + "개\n" + store.targetNameDescription() + " · " + store.targetDateDescription());
        setScreen("설정", body, "settings");
    }

    private void setTargetName() {
        EditText input = new EditText(this);
        input.setText(store.targetName());
        new AlertDialog.Builder(this)
                .setTitle("D-day 이름")
                .setView(input)
                .setPositiveButton("저장", (dialog, which) -> {
                    store.setTargetName(input.getText().toString());
                    showSettings();
                })
                .setNegativeButton("취소", null)
                .show();
    }

    private void setTargetDate() {
        Calendar cal = Calendar.getInstance();
        Long saved = store.targetDateMillis();
        if (saved != null) cal.setTimeInMillis(saved);
        DatePickerDialog dialog = new DatePickerDialog(this, (DatePicker view, int year, int month, int dayOfMonth) -> {
            Calendar selected = Calendar.getInstance();
            selected.set(year, month, dayOfMonth, 0, 0, 0);
            store.setTargetDateMillis(selected.getTimeInMillis());
            showSettings();
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        dialog.show();
    }

    private void showCsvHelp() {
        new AlertDialog.Builder(this)
                .setTitle("CSV 작성 형식")
                .setMessage("term,meaning,reading,example,exampleMeaning\napple,사과,apple,I eat an apple.,나는 사과를 먹는다.\n\nterm/meaning/reading은 필수이고 예문과 해석은 선택입니다.")
                .setPositiveButton("확인", null)
                .show();
    }

    private LinearLayout verticalScroll() {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setTag(TAG_SCROLL_BODY);
        return body;
    }

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(16), dp(18), dp(16));
        card.setBackgroundColor(Color.WHITE);
        return card;
    }

    private LinearLayout cardWith(View view) {
        LinearLayout card = card();
        card.addView(view);
        return card;
    }

    private TextView text(String value, int sp, int style, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sp);
        view.setTypeface(Typeface.DEFAULT, style);
        view.setTextColor(color);
        view.setLineSpacing(dp(2), 1.0f);
        view.setPadding(0, dp(4), 0, dp(4));
        return view;
    }

    private Button primaryButton(String label, Runnable action) {
        Button button = plainButton(label);
        button.setTextColor(Color.WHITE);
        button.setBackgroundColor(0xFF165C7D);
        button.setOnClickListener(v -> action.run());
        return button;
    }

    private Button outlineButton(String label, Runnable action) {
        Button button = plainButton(label);
        button.setTextColor(0xFF165C7D);
        button.setBackgroundColor(Color.WHITE);
        button.setOnClickListener(v -> action.run());
        return button;
    }

    private Button plainButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setMinHeight(dp(46));
        button.setPadding(dp(8), 0, dp(8), 0);
        return button;
    }

    private Space space(int dp) {
        Space space = new Space(this);
        space.setLayoutParams(new LinearLayout.LayoutParams(1, dp(dp)));
        return space;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    final class StudySession {
        final List<Word> queue;
        final int totalCount;
        final String bookId;
        final int index;
        int memorizedCount = 0;
        int reviewCount = 0;
        Word lastWord;
        StudyState lastState;
        final Set<String> reviewed = new HashSet<>();

        StudySession(List<Word> words, String bookId, int index) {
            this.queue = new ArrayList<>(words);
            Collections.shuffle(queue);
            this.totalCount = words.size();
            this.bookId = bookId;
            this.index = index;
        }

        Word currentWord() {
            return queue.isEmpty() ? null : queue.get(0);
        }

        void markCurrentAsMemorized() {
            if (queue.isEmpty()) return;
            Word word = queue.remove(0);
            memorizedCount++;
            lastWord = word;
            lastState = StudyState.MEMORIZED;
            store.mark(word, StudyState.MEMORIZED);
        }

        void markCurrentForReview() {
            if (queue.isEmpty()) return;
            Word word = queue.remove(0);
            if (reviewed.add(word.term)) reviewCount++;
            lastWord = word;
            lastState = StudyState.REVIEW;
            store.mark(word, StudyState.REVIEW);
            insertReviewWord(queue, word);
        }

        boolean undoLastAction() {
            if (lastWord == null) return false;
            if (lastState == StudyState.MEMORIZED) memorizedCount = Math.max(0, memorizedCount - 1);
            if (lastState == StudyState.REVIEW && reviewed.remove(lastWord.term)) reviewCount = Math.max(0, reviewCount - 1);
            queue.remove(lastWord);
            queue.add(0, lastWord);
            store.mark(lastWord, StudyState.NEW);
            lastWord = null;
            lastState = null;
            return true;
        }

        void markCompleted(WordStore store) {
            store.markSessionCompleted(bookId, index);
        }
    }

    final class WordStore {
        private static final String PREFS = "vocaflow";
        private static final String DEFAULT_WORDS = "defaultWords";
        private static final String CUSTOM_BOOKS = "customBooks";
        private static final String SESSION_COUNT = "sessionCount";
        private static final String QUICK_BOOK = "quickBook";
        private static final String COMPLETED = "completedSessions";
        private static final String TARGET_DATE = "targetDate";
        private static final String TARGET_NAME = "targetName";
        private static final String DDAY = "dday";
        private static final String STUDY_DAYS = "studyDays";
        private final SharedPreferences prefs;

        WordStore(Activity activity) {
            prefs = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        }

        List<WordBook> books() {
            List<WordBook> books = new ArrayList<>();
            books.add(new WordBook("default", "기본 단어장", loadDefaultWords()));
            books.addAll(loadCustomBooks());
            return books;
        }

        List<Word> allWords() {
            List<Word> words = new ArrayList<>();
            for (WordBook book : books()) words.addAll(book.words);
            return words;
        }

        WordBook quickStudyBook() {
            String saved = prefs.getString(QUICK_BOOK, "default");
            for (WordBook book : books()) if (book.id.equals(saved)) return book;
            return books().get(0);
        }

        void setQuickStudyBook(String id) {
            prefs.edit().putString(QUICK_BOOK, id).apply();
        }

        int sessionWordCount() {
            int saved = prefs.getInt(SESSION_COUNT, 10);
            return saved <= 0 ? 10 : saved;
        }

        void setSessionWordCount(int count) {
            int bounded = Math.max(5, Math.min(100, count));
            prefs.edit().putInt(SESSION_COUNT, bounded).remove(COMPLETED).apply();
        }

        StudySlice nextQuickStudySession() {
            WordBook book = quickStudyBook();
            int index = nextIncompleteSessionIndex(book);
            return new StudySlice(book, index, wordsForSession(book, index));
        }

        int sessionCount(WordBook book) {
            return Math.max(1, (int) Math.ceil(book.words.size() / (double) sessionWordCount()));
        }

        int nextIncompleteSessionIndex(WordBook book) {
            for (int i = 0; i < sessionCount(book); i++) {
                if (!completedKeys().contains(book.id + ":" + i)) return i;
            }
            return 0;
        }

        List<Word> wordsForSession(WordBook book, int index) {
            int start = index * sessionWordCount();
            int end = Math.min(start + sessionWordCount(), book.words.size());
            if (start >= end) return new ArrayList<>(book.words);
            return new ArrayList<>(book.words.subList(start, end));
        }

        int completedSessionCount(String bookId) {
            int count = 0;
            for (String key : completedKeys()) if (key.startsWith(bookId + ":")) count++;
            return count;
        }

        void markSessionCompleted(String bookId, int index) {
            Set<String> keys = completedKeys();
            keys.add(bookId + ":" + index);
            prefs.edit().putStringSet(COMPLETED, keys).putStringSet(STUDY_DAYS, studyDaysWithToday()).apply();
        }

        void mark(Word word, StudyState state) {
            List<Word> defaults = loadDefaultWords();
            boolean changedDefault = false;
            for (Word saved : defaults) {
                if (saved.term.equals(word.term)) {
                    saved.state = state;
                    changedDefault = true;
                }
            }
            if (changedDefault) {
                saveWords(DEFAULT_WORDS, defaults);
                return;
            }
            List<WordBook> customs = loadCustomBooks();
            for (WordBook book : customs) {
                for (Word saved : book.words) if (saved.term.equals(word.term)) saved.state = state;
            }
            saveCustomBooks(customs);
        }

        void addCustomBook(String name, List<Word> words) {
            List<WordBook> customs = loadCustomBooks();
            customs.add(new WordBook(UUID.randomUUID().toString(), name.trim().isEmpty() ? "가져온 단어장" : name, words));
            saveCustomBooks(customs);
        }

        void renameBook(String id, String name) {
            List<WordBook> customs = loadCustomBooks();
            for (WordBook book : customs) if (book.id.equals(id) && !name.trim().isEmpty()) book.name = name.trim();
            saveCustomBooks(customs);
        }

        void deleteBook(String id) {
            List<WordBook> customs = loadCustomBooks();
            for (int i = customs.size() - 1; i >= 0; i--) {
                if (customs.get(i).id.equals(id)) {
                    customs.remove(i);
                }
            }
            saveCustomBooks(customs);
            if (id.equals(prefs.getString(QUICK_BOOK, "default"))) setQuickStudyBook("default");
        }

        void resetStudyStates() {
            prefs.edit().remove(DEFAULT_WORDS).remove(COMPLETED).remove(STUDY_DAYS).apply();
            List<WordBook> customs = loadCustomBooks();
            for (WordBook book : customs) for (Word word : book.words) word.state = StudyState.NEW;
            saveCustomBooks(customs);
        }

        boolean isDdayEnabled() {
            return prefs.getBoolean(DDAY, false);
        }

        void setDdayEnabled(boolean enabled) {
            prefs.edit().putBoolean(DDAY, enabled).apply();
        }

        String targetName() {
            return prefs.getString(TARGET_NAME, "");
        }

        void setTargetName(String name) {
            prefs.edit().putString(TARGET_NAME, name.trim()).apply();
        }

        String targetNameDescription() {
            String name = targetName();
            return name.isEmpty() ? "D-day 이름을 설정하세요" : name;
        }

        Long targetDateMillis() {
            return prefs.contains(TARGET_DATE) ? prefs.getLong(TARGET_DATE, 0) : null;
        }

        void setTargetDateMillis(long millis) {
            prefs.edit().putLong(TARGET_DATE, millis).apply();
        }

        boolean shouldShowDday() {
            return isDdayEnabled() && targetDateMillis() != null;
        }

        String dDayText() {
            Long target = targetDateMillis();
            if (target == null) return "D-day 설정";
            Calendar today = Calendar.getInstance();
            today.set(Calendar.HOUR_OF_DAY, 0);
            today.set(Calendar.MINUTE, 0);
            today.set(Calendar.SECOND, 0);
            today.set(Calendar.MILLISECOND, 0);
            long diff = (target - today.getTimeInMillis()) / (24L * 60L * 60L * 1000L);
            if (diff > 0) return "D-" + diff;
            if (diff == 0) return "D-day";
            return "D+" + Math.abs(diff);
        }

        String targetDateDescription() {
            Long target = targetDateMillis();
            if (target == null) return "목표일을 설정하세요";
            return new SimpleDateFormat("yyyy년 M월 d일", Locale.KOREA).format(target);
        }

        int streakCount() {
            Set<String> days = prefs.getStringSet(STUDY_DAYS, new HashSet<>());
            Calendar date = Calendar.getInstance();
            SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.KOREA);
            int count = 0;
            while (days.contains(format.format(date.getTime()))) {
                count++;
                date.add(Calendar.DATE, -1);
            }
            return count;
        }

        private Set<String> completedKeys() {
            return new HashSet<>(prefs.getStringSet(COMPLETED, new HashSet<>()));
        }

        private Set<String> studyDaysWithToday() {
            Set<String> days = new HashSet<>(prefs.getStringSet(STUDY_DAYS, new HashSet<>()));
            days.add(new SimpleDateFormat("yyyy-MM-dd", Locale.KOREA).format(Calendar.getInstance().getTime()));
            return days;
        }

        private List<Word> loadDefaultWords() {
            String saved = prefs.getString(DEFAULT_WORDS, null);
            if (saved == null) return sampleWords();
            List<Word> words = parseWords(saved);
            return words.isEmpty() ? sampleWords() : words;
        }

        private List<WordBook> loadCustomBooks() {
            List<WordBook> books = new ArrayList<>();
            String saved = prefs.getString(CUSTOM_BOOKS, "[]");
            try {
                JSONArray array = new JSONArray(saved);
                for (int i = 0; i < array.length(); i++) {
                    JSONObject object = array.getJSONObject(i);
                    books.add(new WordBook(object.getString("id"), object.getString("name"), parseWords(object.getJSONArray("words").toString())));
                }
            } catch (JSONException ignored) {
            }
            return books;
        }

        private List<Word> parseWords(String json) {
            List<Word> words = new ArrayList<>();
            try {
                JSONArray array = new JSONArray(json);
                for (int i = 0; i < array.length(); i++) words.add(Word.fromJson(array.getJSONObject(i)));
            } catch (JSONException ignored) {
            }
            return words;
        }

        private void saveWords(String key, List<Word> words) {
            JSONArray array = new JSONArray();
            for (Word word : words) {
                try {
                    array.put(word.toJson());
                } catch (JSONException ignored) {
                }
            }
            prefs.edit().putString(key, array.toString()).apply();
        }

        private void saveCustomBooks(List<WordBook> books) {
            JSONArray array = new JSONArray();
            for (WordBook book : books) {
                try {
                    JSONObject object = new JSONObject();
                    object.put("id", book.id);
                    object.put("name", book.name);
                    JSONArray words = new JSONArray();
                    for (Word word : book.words) words.put(word.toJson());
                    object.put("words", words);
                    array.put(object);
                } catch (JSONException ignored) {
                }
            }
            prefs.edit().putString(CUSTOM_BOOKS, array.toString()).apply();
        }

        private List<Word> sampleWords() {
            List<Word> words = new ArrayList<>();
            words.add(new Word("abandon", "버리다, 포기하다", "uh-ban-duhn", "Do not abandon your plan too early.", "계획을 너무 일찍 포기하지 마세요.", StudyState.NEW));
            words.add(new Word("ability", "능력", "uh-bil-i-tee", "She has the ability to solve problems.", "그녀는 문제를 해결할 능력이 있다.", StudyState.NEW));
            words.add(new Word("accept", "받아들이다", "ak-sept", "Please accept my apology.", "제 사과를 받아주세요.", StudyState.NEW));
            words.add(new Word("achieve", "성취하다", "uh-cheev", "You can achieve your goal with practice.", "연습하면 목표를 이룰 수 있다.", StudyState.NEW));
            words.add(new Word("active", "활동적인", "ak-tiv", "He is active in the school club.", "그는 학교 동아리에서 활동적이다.", StudyState.NEW));
            words.add(new Word("adapt", "적응하다", "uh-dapt", "Students adapt to new classes quickly.", "학생들은 새 수업에 빠르게 적응한다.", StudyState.NEW));
            words.add(new Word("advice", "조언", "ad-vise", "My teacher gave me useful advice.", "선생님이 유용한 조언을 주셨다.", StudyState.NEW));
            words.add(new Word("affect", "영향을 미치다", "uh-fekt", "Weather can affect your mood.", "날씨는 기분에 영향을 줄 수 있다.", StudyState.NEW));
            words.add(new Word("agree", "동의하다", "uh-gree", "I agree with your opinion.", "나는 네 의견에 동의한다.", StudyState.NEW));
            words.add(new Word("allow", "허락하다", "uh-low", "The app allows users to study words.", "앱은 사용자가 단어를 공부하게 해 준다.", StudyState.NEW));
            words.add(new Word("balance", "균형", "bal-uhns", "Good habits create balance.", "좋은 습관은 균형을 만든다.", StudyState.NEW));
            words.add(new Word("challenge", "도전", "chal-inj", "This project is a good challenge.", "이 프로젝트는 좋은 도전이다.", StudyState.NEW));
            words.add(new Word("compare", "비교하다", "kuhm-pair", "Compare the answer with the meaning.", "답을 뜻과 비교해라.", StudyState.NEW));
            words.add(new Word("complete", "완료하다", "kuhm-pleet", "Complete the study session.", "학습 세션을 완료해라.", StudyState.NEW));
            words.add(new Word("continue", "계속하다", "kuhn-tin-yoo", "Continue until all cards are done.", "모든 카드가 끝날 때까지 계속해라.", StudyState.NEW));
            return words;
        }
    }
}
