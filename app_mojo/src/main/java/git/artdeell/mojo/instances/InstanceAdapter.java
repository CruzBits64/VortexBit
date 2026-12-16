package git.artdeell.mojo.instances;

import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import git.artdeell.mojo.R;

import git.artdeell.mojo.Tools;

import fr.spse.extended_view.ExtendedTextView;

/*
 * Adapter for listing launcher profiles in a Spinner
 */
public class InstanceAdapter extends BaseAdapter {
    private Instances mInstances;
    private int mSelectionIndex;
    private final InstanceAdapterExtra[] mExtraEntires;


    public InstanceAdapter(InstanceAdapterExtra[] extraEntries) {
        if(extraEntries == null) extraEntries = new InstanceAdapterExtra[0];
        mExtraEntires = extraEntries;
    }
    /**
     * @return how much entries (both instances and extra adapter entries) are in the adapter right now
     */
    @Override
    public int getCount() {
        if(mInstances == null) return mExtraEntires.length;
        return mInstances.list.size() + mExtraEntires.length;
    }
    /**
     * Gets the adapter entry at a given index
     * @param position index to retrieve
     * @return Instance, ProfileAdapterExtra or null
     */
    @Override
    public Object getItem(int position) {
        if(mInstances == null) return mExtraEntires[position];
        int instanceListSize = mInstances.list.size();
        int extraPosition = position - instanceListSize;
        if(position < instanceListSize) {
            return mInstances.list.get(position);
        }else if(extraPosition >= 0 && extraPosition < mExtraEntires.length){
            return mExtraEntires[extraPosition];
        }
        return null;
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View v = convertView;
        if (v == null) v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_frost_profile_picker, parent, false);
        setView(v, position, true);
        return v;
    }

    public void setViewInstance(View v, DisplayInstance i, int idx, boolean displaySelection) {
        Drawable cachedIcon = InstanceIconProvider.fetchIcon(v.getResources(), i);

        // The selected profile is also rendered directly inside the dashboard spinner.
        // Keep that compact label while using richer cards in the refreshed picker.
        if (v instanceof ExtendedTextView) {
            ExtendedTextView extendedTextView = (ExtendedTextView) v;
            extendedTextView.setCompoundDrawablesRelative(cachedIcon, null, extendedTextView.getCompoundsDrawables()[2], null);
            String profileName = Tools.validOrNullString(i.name);
            String versionName = displayVersion(v, i.versionId);
            if (versionName == null && profileName != null) extendedTextView.setText(profileName);
            else if (versionName != null && profileName == null) extendedTextView.setText(versionName);
            else extendedTextView.setText(String.format("%s - %s", profileName, versionName));
            if (idx == mSelectionIndex && displaySelection) {
                extendedTextView.setBackgroundColor(ColorUtils.setAlphaComponent(Color.WHITE, 60));
            } else {
                extendedTextView.setBackgroundColor(Color.TRANSPARENT);
            }
            return;
        }

        ImageView icon = v.findViewById(R.id.frost_profile_picker_icon);
        TextView name = v.findViewById(R.id.frost_profile_picker_name);
        TextView version = v.findViewById(R.id.frost_profile_picker_version);
        ImageView selected = v.findViewById(R.id.frost_profile_picker_selected);
        String profileName = Tools.validOrNullString(i.name);
        String versionName = displayVersion(v, i.versionId);
        if (profileName == null) {
            if (versionName == null) name.setText(R.string.frost_profile_picker_instance);
            else name.setText(versionName);
            version.setText(R.string.frost_profile_picker_instance);
        } else {
            name.setText(profileName);
            if (versionName == null || versionName.equals(profileName))
                version.setText(R.string.frost_profile_picker_instance);
            else version.setText(versionName);
        }
        icon.setImageDrawable(cachedIcon);
        icon.clearColorFilter();
        boolean isSelected = idx == mSelectionIndex && displaySelection;
        selected.setVisibility(isSelected ? View.VISIBLE : View.GONE);
        v.setBackgroundResource(isSelected ? R.drawable.frost_profile_picker_selected_row
                : R.drawable.frost_profile_picker_row);
        v.setSelected(isSelected);
    }

    private String displayVersion(View view, String versionName) {
        versionName = Tools.validOrNullString(versionName);
        if (versionName == null) return null;
        if (Instance.VERSION_LATEST_RELEASE.equalsIgnoreCase(versionName))
            return view.getContext().getString(R.string.profiles_latest_release);
        if (Instance.VERSION_LATEST_SNAPSHOT.equalsIgnoreCase(versionName))
            return view.getContext().getString(R.string.profiles_latest_snapshot);
        return versionName;
    }

    public void setViewExtra(View v, InstanceAdapterExtra extra) {
        if (v instanceof ExtendedTextView) {
            ExtendedTextView extendedTextView = (ExtendedTextView) v;
            extendedTextView.setCompoundDrawablesRelative(extra.icon, null, extendedTextView.getCompoundsDrawables()[2], null);
            extendedTextView.setText(extra.name);
            extendedTextView.setBackgroundColor(Color.TRANSPARENT);
            return;
        }

        ImageView icon = v.findViewById(R.id.frost_profile_picker_icon);
        icon.setImageDrawable(extra.icon);
        icon.setColorFilter(0xff7046b9);
        ((TextView) v.findViewById(R.id.frost_profile_picker_name)).setText(extra.name);
        ((TextView) v.findViewById(R.id.frost_profile_picker_version)).setText(R.string.frost_profile_picker_create);
        v.findViewById(R.id.frost_profile_picker_selected).setVisibility(View.GONE);
        v.setBackgroundResource(R.drawable.frost_profile_picker_row);
        v.setSelected(false);
    }

    public void setView(View v, int index, boolean displaySelection) {
        Object object = getItem(index);
        if(object instanceof DisplayInstance) {
            setViewInstance(v, (DisplayInstance) object, index, displaySelection);
        }else if(object instanceof InstanceAdapterExtra) {
            setViewExtra(v, (InstanceAdapterExtra) object);
        }
    }

    public void applySelectionIndex(int index) {
        mSelectionIndex = index;
    }

    public void applyInstances(Instances instances) {
        mInstances = instances;
        mSelectionIndex = instances.selectedIndex;
        notifyDataSetChanged();
    }
}
