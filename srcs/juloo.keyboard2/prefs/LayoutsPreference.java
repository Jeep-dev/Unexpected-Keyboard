package juloo.keyboard2.prefs;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.View;
import android.widget.ArrayAdapter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import juloo.keyboard2.*;
import org.json.JSONException;
import org.json.JSONObject;

public class LayoutsPreference extends ListGroupPreference<LayoutsPreference.Layout>
{
  static final String KEY = "layouts";
  static final String DEFAULT_TERMINAL_CLEAN_ZH_XML =
      "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n" +
      "<keyboard name=\"Terminal Clean\" script=\"latin\" bottom_row=\"false\" locale_extra_keys=\"false\">\n" +
      "  <row>\n" +
      "    <key c=\"q\" ne=\"1\"/>\n" +
      "    <key c=\"w\" nw=\"~\" ne=\"2\" sw=\"\\@\"/>\n" +
      "    <key c=\"e\" nw=\"!\" ne=\"3\" sw=\"\\#\"/>\n" +
      "    <key c=\"r\" ne=\"4\" sw=\"$\"/>\n" +
      "    <key c=\"t\" ne=\"5\" sw=\"%\"/>\n" +
      "    <key c=\"y\" ne=\"6\" sw=\"^\"/>\n" +
      "    <key c=\"u\" ne=\"7\" sw=\"&amp;\"/>\n" +
      "    <key c=\"i\" ne=\"8\" sw=\"*\"/>\n" +
      "    <key c=\"o\" ne=\"9\" sw=\"(\" se=\")\"/>\n" +
      "    <key c=\"p\" ne=\"0\"/>\n" +
      "  </row>\n" +
      "  <row>\n" +
      "    <key shift=\"0.5\" c=\"a\" ne=\"`\"/>\n" +
      "    <key c=\"s\" ne=\"esc\" sw=\"tab\"/>\n" +
      "    <key c=\"d\" ne=\"ctrl\" sw=\"alt\" se=\"delete_word\"/>\n" +
      "    <key c=\"f\" nw=\"home\" ne=\"end\" sw=\"left\" se=\"right\"/>\n" +
      "    <key c=\"g\" ne=\"_\" sw=\"-\"/>\n" +
      "    <key c=\"h\" ne=\"=\" sw=\"+\"/>\n" +
      "    <key c=\"j\" sw=\"{\" se=\"}\"/>\n" +
      "    <key c=\"k\" sw=\"[\" se=\"]\"/>\n" +
      "    <key c=\"l\" ne=\"|\" sw=\"\\\\\"/>\n" +
      "  </row>\n" +
      "  <row>\n" +
      "    <key width=\"1.5\" role=\"action\" c=\"shift\"/>\n" +
      "    <key c=\"z\" ne=\"undo\" sw=\"redo\" se=\"selectAll\"/>\n" +
      "    <key c=\"x\" nw=\"cut\" ne=\"copy\" sw=\"paste\"/>\n" +
      "    <key c=\"c\" ne=\"&lt;\" sw=\".\"/>\n" +
      "    <key c=\"v\" ne=\"&gt;\" sw=\",\"/>\n" +
      "    <key c=\"b\" ne=\"\\?\" sw=\"/\"/>\n" +
      "    <key c=\"n\" ne=\":\" sw=\";\"/>\n" +
      "    <key c=\"m\" ne=\"&quot;\" sw=\"'\"/>\n" +
      "    <key width=\"1.5\" role=\"action\" c=\"backspace\" ne=\"delete\"/>\n" +
      "  </row>\n" +
      "  <row height=\"0.95\">\n" +
      "    <key width=\"1.6\" role=\"action\" key0=\"switch_numeric\" key3=\"switch_clipboard\"/>\n" +
      "    <key width=\"1.2\" role=\"action\" key0=\"toggle_zh\" key2=\"change_method\" key3=\"switch_emoji\" key4=\"config\"/>\n" +
      "    <key width=\"5.5\" role=\"space_bar\" key0=\"space\" key7=\"switch_forward\" key8=\"switch_backward\"/>\n" +
      "    <key width=\"1.7\" role=\"action\" key0=\"enter\" key2=\"action\"/>\n" +
      "  </row>\n" +
      "</keyboard>";
  public static final List<Layout> DEFAULT =
    Collections.singletonList((Layout)CustomLayout.parse(DEFAULT_TERMINAL_CLEAN_ZH_XML));
  static final ListGroupPreference.Serializer<Layout> SERIALIZER =
    new Serializer();

  /** Text displayed for each layout in the dialog list. */
  String[] _layout_display_names;

  public LayoutsPreference(Context ctx, AttributeSet attrs)
  {
    super(ctx, attrs);
    setKey(KEY);
    Resources res = ctx.getResources();
    _layout_display_names = res.getStringArray(R.array.pref_layout_entries);
  }

  /** Obtained from [res/values/layouts.xml]. */
  static List<String> _unsafe_layout_ids_str = null;
  static TypedArray _unsafe_layout_ids_res = null;

  /** Layout internal names. Contains "system" and "custom". */
  public static List<String> get_layout_names(Resources res)
  {
    if (_unsafe_layout_ids_str == null)
      _unsafe_layout_ids_str = Arrays.asList(
          res.getStringArray(R.array.pref_layout_values));
    return _unsafe_layout_ids_str;
  }

  /** Layout resource id for a layout name. [-1] if not found. */
  public static int layout_id_of_name(Resources res, String name)
  {
    if (_unsafe_layout_ids_res == null)
      _unsafe_layout_ids_res = res.obtainTypedArray(R.array.layout_ids);
    int i = get_layout_names(res).indexOf(name);
    if (i >= 0)
      return _unsafe_layout_ids_res.getResourceId(i, 0);
    return -1;
  }

  /** [null] for the "system" layout. */
  public static List<KeyboardData> load_from_preferences(Resources res, SharedPreferences prefs)
  {
    List<KeyboardData> layouts = new ArrayList<KeyboardData>();
    for (Layout l : load_from_preferences(KEY, prefs, DEFAULT, SERIALIZER))
    {
      if (l instanceof NamedLayout)
        layouts.add(layout_of_string(res, ((NamedLayout)l).name));
      else if (l instanceof CustomLayout)
        layouts.add(((CustomLayout)l).parsed);
      else // instanceof SystemLayout
        layouts.add(null);
    }
    return layouts;
  }

  /** Does not call [prefs.commit()]. */
  public static void save_to_preferences(SharedPreferences.Editor prefs, List<Layout> items)
  {
    save_to_preferences(KEY, prefs, items, SERIALIZER);
  }

  public static KeyboardData layout_of_string(Resources res, String name)
  {
    int id = layout_id_of_name(res, name);
    if (id > 0)
      return KeyboardData.load(res, id);
    // Might happen when the app is downgraded, return the system layout.
    return null;
  }

  @Override
  protected void onSetInitialValue(boolean restoreValue, Object defaultValue)
  {
    super.onSetInitialValue(restoreValue, defaultValue);
    if (_values.size() == 0)
      set_values(new ArrayList<Layout>(DEFAULT), false);
  }

  String label_of_layout(Layout l)
  {
    if (l instanceof NamedLayout)
    {
      String lname = ((NamedLayout)l).name;
      int value_i = get_layout_names(getContext().getResources()).indexOf(lname);
      return value_i < 0 ? lname : _layout_display_names[value_i];
    }
    else if (l instanceof CustomLayout)
    {
      // Use the layout's name if possible
      CustomLayout cl = (CustomLayout)l;
      if (cl.parsed != null && cl.parsed.name != null
          && !cl.parsed.name.equals(""))
        return cl.parsed.name;
      else
        return getContext().getString(R.string.pref_layout_e_custom);
    }
    else // instanceof SystemLayout
      return getContext().getString(R.string.pref_layout_e_system);
  }

  @Override
  String label_of_value(Layout value, int i)
  {
    return getContext().getString(R.string.pref_layouts_item, i + 1,
        label_of_layout(value));
  }

  @Override
  AddButton on_attach_add_button(AddButton prev_btn)
  {
    if (prev_btn == null)
      return new LayoutsAddButton(getContext());
    return prev_btn;
  }

  @Override
  boolean should_allow_remove_item(Layout value)
  {
    return (_values.size() > 1 && !(value instanceof CustomLayout));
  }

  @Override
  ListGroupPreference.Serializer<Layout> get_serializer() { return SERIALIZER; }

  void select_dialog(final SelectionCallback callback)
  {
    ArrayAdapter layouts = new ArrayAdapter(getContext(), android.R.layout.simple_list_item_1, _layout_display_names);
    new AlertDialog.Builder(getContext())
      .setView(View.inflate(getContext(), R.layout.dialog_edit_text, null))
      .setAdapter(layouts, new DialogInterface.OnClickListener(){
        public void onClick(DialogInterface _dialog, int which)
        {
          String name = get_layout_names(getContext().getResources()).get(which);
          switch (name)
          {
            case "system":
              callback.select(new SystemLayout());
              break;
            case "custom":
              select_custom(callback, read_initial_custom_layout());
              break;
            default:
              callback.select(new NamedLayout(name));
              break;
          }
        }
      })
      .show();
  }

  /** Dialog for specifying a custom layout. [initial_text] is the layout
      description when modifying a layout. */
  void select_custom(final SelectionCallback callback, String initial_text)
  {
    boolean allow_remove = callback.allow_remove() && _values.size() > 1;
    CustomLayoutEditDialog.show(getContext(), initial_text, allow_remove,
        new CustomLayoutEditDialog.Callback()
        {
          public void select(String text)
          {
            if (text == null)
              callback.select(null);
            else
              callback.select(CustomLayout.parse(text));
          }

          public String validate(String text)
          {
            try
            {
              KeyboardData.load_string_exn(text);
              return null; // Validation passed
            }
            catch (Exception e)
            {
              return e.getMessage();
            }
          }
        });
  }

  /** Called when modifying a layout. Custom layouts behave differently. */
  @Override
  void select(final SelectionCallback callback, Layout prev_layout)
  {
    if (prev_layout != null && prev_layout instanceof CustomLayout)
      select_custom(callback, ((CustomLayout)prev_layout).xml);
    else
      select_dialog(callback);
  }

  /** The initial text for the custom layout entry box. The qwerty_us layout is
      a good default and contains a bit of documentation. */
  String read_initial_custom_layout()
  {
    try
    {
      Resources res = getContext().getResources();
      return Utils.read_all_utf8(res.openRawResource(R.raw.latn_qwerty_us));
    }
    catch (Exception _e)
    {
      return "";
    }
  }

  class LayoutsAddButton extends AddButton
  {
    public LayoutsAddButton(Context ctx)
    {
      super(ctx);
      setLayoutResource(R.layout.pref_layouts_add_btn);
    }
  }

  /** A layout selected by the user. The only implementations are
      [NamedLayout], [SystemLayout] and [CustomLayout]. */
  public interface Layout {}

  public static final class SystemLayout implements Layout
  {
    public SystemLayout() {}
  }

  /** The name of a layout defined in [srcs/layouts]. */
  public static final class NamedLayout implements Layout
  {
    public final String name;
    public NamedLayout(String n) { name = n; }
  }

  /** The XML description of a custom layout. */
  public static final class CustomLayout implements Layout
  {
    public final String xml;
    /** Might be null. */
    public final KeyboardData parsed;
    public CustomLayout(String xml_, KeyboardData k) { xml = xml_; parsed = k; }
    public static CustomLayout parse(String xml)
    {
      KeyboardData parsed = null;
      try { parsed = KeyboardData.load_string_exn(xml); }
      catch (Exception e) {}
      return new CustomLayout(xml, parsed);
    }
  }

  /** Named layouts are serialized to strings and custom layouts to JSON
      objects with a [kind] field. */
  public static class Serializer implements ListGroupPreference.Serializer<Layout>
  {
    public Layout load_item(Object obj) throws JSONException
    {
      if (obj instanceof String)
      {
        String name = (String)obj;
        if (name.equals("system"))
          return new SystemLayout();
        return new NamedLayout(name);
      }
      JSONObject obj_ = (JSONObject)obj;
      switch (obj_.getString("kind"))
      {
        case "custom": return CustomLayout.parse(obj_.getString("xml"));
        case "system": default: return new SystemLayout();
      }
    }

    public Object save_item(Layout v) throws JSONException
    {
      if (v instanceof NamedLayout)
        return ((NamedLayout)v).name;
      if (v instanceof CustomLayout)
        return new JSONObject().put("kind", "custom")
          .put("xml", ((CustomLayout)v).xml);
      return new JSONObject().put("kind", "system");
    }
  }
}
