package com.example.bookticket.ui;

import android.graphics.Color;
import android.view.View;
import android.widget.TextView;

import com.example.bookticket.R;
import com.example.bookticket.data.chain.ChainStatus;

/** Shows a ticket's blockchain verification on the e-ticket. */
final class ChainBadge {
    private ChainBadge() {}

    static void show(TextView status, TextView hash, ChainStatus chain) {
        if (chain == null) return;
        status.setVisibility(View.VISIBLE);
        switch (chain.state) {
            case VERIFIED:
                status.setText(status.getContext().getString(R.string.chain_verified,
                        chain.block.height, chain.chainLength - 1));
                break;
            case TAMPERED:
                status.setText(R.string.chain_tampered);
                status.setTextColor(Color.rgb(0xB3, 0x26, 0x1E));
                break;
            default:
                status.setText(R.string.chain_not_recorded);
                return;
        }
        hash.setVisibility(View.VISIBLE);
        hash.setText(hash.getContext().getString(R.string.chain_hash, shorten(chain.block.hash),
                shorten(chain.block.previousHash), chain.block.nonce));
    }

    private static String shorten(String hash) {
        return hash.substring(0, 12) + "…" + hash.substring(hash.length() - 6);
    }
}
